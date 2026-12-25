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
    private final AuthenticationService authenticationService;

    public HistoryService(HistoryRepository historyRepository, Clock clock) {
        this.historyRepository = Objects.requireNonNull(historyRepository, "History repository must not be null");
        this.clock = Objects.requireNonNull(clock, "Clock must not be null");
        this.userRepository = null;
        this.authenticationService = null;
    }

    public HistoryService(
            HistoryRepository historyRepository,
            Clock clock,
            UserRepository userRepository) {
        this.historyRepository = Objects.requireNonNull(historyRepository, "History repository must not be null");
        this.clock = Objects.requireNonNull(clock, "Clock must not be null");
        this.userRepository = userRepository;
        this.authenticationService = null;
    }

    @Autowired
    public HistoryService(
            HistoryRepository historyRepository,
            Clock clock,
            AuthenticationService authenticationService) {
        this.historyRepository = Objects.requireNonNull(historyRepository, "History repository must not be null");
        this.clock = Objects.requireNonNull(clock, "Clock must not be null");
        this.userRepository = null;
        this.authenticationService = authenticationService;
    }

    @Override
    public void onTrackStarted(Track track) {
        User user = currentUser();
        historyRepository.save(user == null
                ? new HistoryEntry(track, clock.instant())
                : new HistoryEntry(user, track, clock.instant()));
    }

    public List<HistoryEntry> listHistory() {
        User user = currentUser();
        return user == null
                ? historyRepository.findAllByOrderByPlayedAtDesc()
                : historyRepository.findAllByUserOrderByPlayedAtDesc(user);
    }

    private User currentUser() {
        if (authenticationService != null) {
            return authenticationService.getCurrentUser();
        }
        return userRepository == null
                ? null
                : userRepository.findByUsername("demo").orElse(null);
    }
}
