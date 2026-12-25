package bg.tues.music.service;

import bg.tues.music.model.HistoryEntry;
import bg.tues.music.model.Track;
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
    private final CurrentUser currentUser;

    public HistoryService(HistoryRepository historyRepository, Clock clock) {
        this.historyRepository = Objects.requireNonNull(historyRepository, "History repository must not be null");
        this.clock = Objects.requireNonNull(clock, "Clock must not be null");
        this.userRepository = null;
        this.currentUser = () -> 0L;
    }

    @Autowired
    public HistoryService(
            HistoryRepository historyRepository,
            Clock clock,
            UserRepository userRepository,
            CurrentUser currentUser) {
        this.historyRepository = Objects.requireNonNull(historyRepository, "History repository must not be null");
        this.clock = Objects.requireNonNull(clock, "Clock must not be null");
        this.userRepository = userRepository;
        this.currentUser = currentUser;
    }

    @Override
    public void onTrackStarted(Track track) {
        long userId = currentUserId();
        historyRepository.save(userId == 0L
                ? new HistoryEntry(track, clock.instant())
                : new HistoryEntry(
                        userRepository.findById(userId).orElseThrow(),
                        track,
                        clock.instant()));
    }

    public List<HistoryEntry> listHistory() {
        long userId = currentUserId();
        return userId == 0L
                ? historyRepository.findAllByOrderByPlayedAtDesc()
                : historyRepository.findAllByUserIdOrderByPlayedAtDesc(userId);
    }

    private long currentUserId() {
        return currentUser == null ? 0L : currentUser.getId();
    }
}
