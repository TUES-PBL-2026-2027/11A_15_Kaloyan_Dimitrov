package bg.tues.music.service;

import bg.tues.music.model.HistoryEntry;
import bg.tues.music.model.Track;
import bg.tues.music.repository.HistoryRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.List;
import java.util.Objects;

@Service
public class HistoryService implements PlaybackListener {
    private final HistoryRepository historyRepository;
    private final Clock clock;

    public HistoryService(HistoryRepository historyRepository, Clock clock) {
        this.historyRepository = Objects.requireNonNull(historyRepository, "History repository must not be null");
        this.clock = Objects.requireNonNull(clock, "Clock must not be null");
    }

    @Override
    public void onTrackStarted(Track track) {
        historyRepository.save(new HistoryEntry(track, clock.instant()));
    }

    public List<HistoryEntry> listHistory() {
        return historyRepository.findAllByOrderByPlayedAtDesc();
    }
}
