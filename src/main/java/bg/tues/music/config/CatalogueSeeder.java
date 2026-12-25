package bg.tues.music.config;

import bg.tues.music.model.Podcast;
import bg.tues.music.model.Song;
import bg.tues.music.model.Track;
import bg.tues.music.model.User;
import bg.tues.music.repository.TrackRepository;
import bg.tues.music.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Component
public class CatalogueSeeder implements ApplicationRunner {
    private static final Logger LOGGER = LoggerFactory.getLogger(CatalogueSeeder.class);

    private static final int TYPE_COLUMN = 0;
    private static final int TITLE_COLUMN = 1;
    private static final int CREATOR_COLUMN = 2;
    private static final int DURATION_SECONDS_COLUMN = 3;
    private static final int AUDIO_PATH_COLUMN = 4;
    private static final int COLUMN_COUNT = 5;
    private static final String HEADER = "type,title,creator,duration_seconds,audio_path";

    private final TrackRepository trackRepository;
    private final UserRepository userRepository;
    private final Resource sampleTracks;

    public CatalogueSeeder(
            TrackRepository trackRepository,
            @Value("classpath:sample-tracks.csv") Resource sampleTracks) {
        this.trackRepository = trackRepository;
        this.userRepository = null;
        this.sampleTracks = sampleTracks;
    }

    @Autowired
    public CatalogueSeeder(
            TrackRepository trackRepository,
            UserRepository userRepository,
            @Value("classpath:sample-tracks.csv") Resource sampleTracks) {
        this.trackRepository = trackRepository;
        this.userRepository = userRepository;
        this.sampleTracks = sampleTracks;
    }

    @Override
    public void run(ApplicationArguments args) throws IOException {
        ensureDemoUser();
        if (trackRepository.count() > 0) {
            return;
        }

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(sampleTracks.getInputStream(), StandardCharsets.UTF_8))) {
            seedFromCsv(reader);
        }
    }

    private void ensureDemoUser() {
        if (userRepository != null && userRepository.findByUsername("demo").isEmpty()) {
                userRepository.save(new User("demo", "development-only-password-hash"));
        }
    }

    void seedFromCsv(BufferedReader reader) throws IOException {
        List<Track> tracks = new ArrayList<>();
        String line;
        int lineNumber = 0;

        while ((line = reader.readLine()) != null) {
            lineNumber++;
            if (lineNumber == 1 && line.trim().equalsIgnoreCase(HEADER)) {
                continue;
            }
            if (line.isBlank()) {
                continue;
            }

            try {
                tracks.add(parseTrack(line));
            } catch (IllegalArgumentException exception) {
                LOGGER.warn("Skipping malformed catalogue CSV line {}: {}", lineNumber, exception.getMessage());
            }
        }

        if (!tracks.isEmpty()) {
            trackRepository.saveAll(tracks);
        }
    }

    private static Track parseTrack(String line) {
        String[] columns = line.split(",", -1);
        if (columns.length != COLUMN_COUNT) {
            throw new IllegalArgumentException("Expected " + COLUMN_COUNT + " columns");
        }

        String title = columns[TITLE_COLUMN].trim();
        String creator = columns[CREATOR_COLUMN].trim();
        int durationSeconds;
        try {
            durationSeconds = Integer.parseInt(columns[DURATION_SECONDS_COLUMN].trim());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Duration must be a whole number");
        }
        String audioPath = columns[AUDIO_PATH_COLUMN].trim();

        return switch (columns[TYPE_COLUMN].trim().toUpperCase(Locale.ROOT)) {
            case "SONG" -> new Song(title, creator, durationSeconds, audioPath);
            case "PODCAST" -> new Podcast(title, creator, durationSeconds, audioPath);
            default -> throw new IllegalArgumentException("Type must be SONG or PODCAST");
        };
    }
}
