package bg.tues.music.service;

import bg.tues.music.model.HistoryEntry;
import bg.tues.music.model.Track;
import bg.tues.music.repository.HistoryRepository;
import bg.tues.music.repository.UserRepository;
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

    public HistoryService(
            HistoryRepository historyRepository,
            Clock clock,
            UserRepository userRepository,
            CurrentUser currentUser) {
        this.historyRepository = Objects.requireNonNull(historyRepository, "History repository must not be null");
        this.clock = Objects.requireNonNull(clock, "Clock must not be null");
        this.userRepository = Objects.requireNonNull(userRepository, "User repository must not be null");
        this.currentUser = Objects.requireNonNull(currentUser, "Current user must not be null");
    }

    @Override
    public void onTrackStarted(Track track) {
        long userId = currentUser.getId();
        historyRepository.save(new HistoryEntry(
                userRepository.findById(userId).orElseThrow(),
                track,
                clock.instant()));
    }

    public List<HistoryEntry> listHistory() {
        return historyRepository.findAllByUserIdOrderByPlayedAtDesc(currentUser.getId());
    }
}
