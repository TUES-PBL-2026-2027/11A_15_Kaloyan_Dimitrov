package bg.tues.music.web;

import bg.tues.music.model.HistoryEntry;

import java.time.Instant;

public record HistoryResponse(Long id, TrackResponse track, Instant playedAt) {
    public static HistoryResponse from(HistoryEntry entry) {
        return new HistoryResponse(
                entry.getId(),
                TrackResponse.from(entry.getTrack()),
                entry.getPlayedAt());
    }
}
