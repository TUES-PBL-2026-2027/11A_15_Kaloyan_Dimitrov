package bg.tues.music.config;

import bg.tues.music.service.MediaLibrary;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.AudioFileFormat;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;

@Component
@Profile("demo")
public class DemoMediaGenerator implements ApplicationRunner {
    private static final Logger LOGGER = LoggerFactory.getLogger(DemoMediaGenerator.class);

    private static final int AUDIO_PATH_COLUMN = 4;
    private static final int COLUMN_COUNT = 5;
    private static final int SAMPLE_RATE = 8_000;
    private static final int SAMPLE_DURATION_SECONDS = 1;
    private static final int BITS_PER_SAMPLE = Short.SIZE;
    private static final int CHANNEL_COUNT = 1;
    private static final int BYTES_PER_SAMPLE = BITS_PER_SAMPLE / Byte.SIZE;
    private static final int BASE_FREQUENCY_HERTZ = 220;
    private static final int FREQUENCY_STEP_HERTZ = 25;
    private static final double AMPLITUDE = 0.25;
    private static final Set<String> AUDIO_EXTENSIONS = Set.of(
            ".wav", ".mp3", ".ogg", ".flac", ".m4a", ".aac", ".wma");

    private final MediaLibrary mediaLibrary;
    private final Resource sampleTracks;

    public DemoMediaGenerator(
            MediaLibrary mediaLibrary,
            @Value("classpath:sample-tracks.csv") Resource sampleTracks) {
        this.mediaLibrary = mediaLibrary;
        this.sampleTracks = sampleTracks;
    }

    @Override
    public void run(ApplicationArguments args) throws IOException {
        Path mediaDirectory = mediaLibrary.getMediaDirectory();
        if (containsAudio(mediaDirectory)) {
            return;
        }

        List<String> audioPaths = readAudioPaths();
        for (int index = 0; index < audioPaths.size(); index++) {
            Path outputFile = mediaLibrary.resolvePath(audioPaths.get(index));
            Files.createDirectories(outputFile.getParent());
            writeSineWave(outputFile, BASE_FREQUENCY_HERTZ + index * FREQUENCY_STEP_HERTZ);
        }
        LOGGER.info("Generated {} demo audio files in {}", audioPaths.size(), mediaDirectory);
    }

    private List<String> readAudioPaths() throws IOException {
        List<String> audioPaths = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(sampleTracks.getInputStream(), StandardCharsets.UTF_8))) {
            String header = reader.readLine();
            if (header == null || !header.trim().equalsIgnoreCase(
                    "type,title,creator,duration_seconds,audio_path")) {
                throw new IOException("Demo catalogue has an unexpected CSV header");
            }

            String line;
            int lineNumber = 1;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank()) {
                    continue;
                }
                String[] columns = line.split(",", -1);
                if (columns.length != COLUMN_COUNT || columns[AUDIO_PATH_COLUMN].isBlank()) {
                    throw new IOException("Malformed demo catalogue row at line " + lineNumber);
                }
                audioPaths.add(columns[AUDIO_PATH_COLUMN].trim());
            }
        }
        return audioPaths;
    }

    private static boolean containsAudio(Path mediaDirectory) throws IOException {
        if (!Files.isDirectory(mediaDirectory)) {
            return false;
        }

        try (Stream<Path> paths = Files.walk(mediaDirectory)) {
            return paths.filter(Files::isRegularFile)
                    .map(path -> path.getFileName().toString().toLowerCase(Locale.ROOT))
                    .anyMatch(DemoMediaGenerator::hasAudioExtension);
        }
    }

    private static boolean hasAudioExtension(String fileName) {
        return AUDIO_EXTENSIONS.stream().anyMatch(fileName::endsWith);
    }

    private static void writeSineWave(Path outputFile, int frequencyHertz) throws IOException {
        int sampleCount = SAMPLE_RATE * SAMPLE_DURATION_SECONDS;
        byte[] audioData = new byte[sampleCount * BYTES_PER_SAMPLE];
        for (int sampleIndex = 0; sampleIndex < sampleCount; sampleIndex++) {
            double angle = 2.0 * Math.PI * frequencyHertz * sampleIndex / SAMPLE_RATE;
            short sample = (short) (Math.sin(angle) * Short.MAX_VALUE * AMPLITUDE);
            audioData[sampleIndex * BYTES_PER_SAMPLE] = (byte) sample;
            audioData[sampleIndex * BYTES_PER_SAMPLE + 1] = (byte) (sample >> Byte.SIZE);
        }

        AudioFormat format = new AudioFormat(
                AudioFormat.Encoding.PCM_SIGNED,
                SAMPLE_RATE,
                BITS_PER_SAMPLE,
                CHANNEL_COUNT,
                BYTES_PER_SAMPLE,
                SAMPLE_RATE,
                false);
        try (AudioInputStream audioStream = new AudioInputStream(
                new ByteArrayInputStream(audioData), format, sampleCount)) {
            int bytesWritten = AudioSystem.write(audioStream, AudioFileFormat.Type.WAVE, outputFile.toFile());
            if (bytesWritten == 0) {
                throw new IOException("No WAV data was written to " + outputFile);
            }
        }
    }
}
