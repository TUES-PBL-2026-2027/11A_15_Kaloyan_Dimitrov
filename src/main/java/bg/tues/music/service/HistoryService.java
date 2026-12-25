package bg.tues.music.service;

import bg.tues.music.model.HistoryEntry;
import bg.tues.music.model.Track;
import bg.tues.music.model.User;
import bg.tues.music.repository.HistoryRepository;
import bg.tues.music.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.List;
import java.util.Objects;

@Service
public class HistoryService implements PlaybackListener {
    private final HistoryRepository historyRepository;
    private final Clock clock;
    private final UserRepository userRepository;

    public HistoryService(HistoryRepository historyRepository, Clock clock) {
        this.historyRepository = Objects.requireNonNull(historyRepository, "History repository must not be null");
        this.clock = Objects.requireNonNull(clock, "Clock must not be null");
        this.userRepository = null;
    }

    @Autowired
    public HistoryService(
            HistoryRepository historyRepository,
            Clock clock,
            UserRepository userRepository) {
        this.historyRepository = Objects.requireNonNull(historyRepository, "History repository must not be null");
        this.clock = Objects.requireNonNull(clock, "Clock must not be null");
        this.userRepository = userRepository;
    }

    @Override
    public void onTrackStarted(Track track) {
        User user = demoUser();
        historyRepository.save(user == null
                ? new HistoryEntry(track, clock.instant())
                : new HistoryEntry(user, track, clock.instant()));
    }

    public List<HistoryEntry> listHistory() {
        User user = demoUser();
        return user == null
                ? historyRepository.findAllByOrderByPlayedAtDesc()
                : historyRepository.findAllByUserOrderByPlayedAtDesc(user);
    }

    private User demoUser() {
        return userRepository == null
                ? null
                : userRepository.findByUsername("demo").orElse(null);
    }
}
