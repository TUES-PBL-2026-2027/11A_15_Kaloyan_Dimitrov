package bg.tues.music.service;

import bg.tues.music.model.Track;

import java.util.List;
import java.util.Optional;

public class RepeatOrder implements PlaybackOrder {
    private static final int NO_POSITION = -1;
    private static final int FIRST_POSITION = 0;
    private static final int STEP = 1;

    @Override
    public PlaybackOrderType type() {
        return PlaybackOrderType.REPEAT;
    }

    @Override
    public Optional<Integer> next(List<Track> tracks, int currentPosition) {
        validatePosition(tracks, currentPosition);
        if (tracks.isEmpty()) {
            return Optional.empty();
        }
        if (currentPosition == NO_POSITION || currentPosition == tracks.size() - STEP) {
            return Optional.of(FIRST_POSITION);
        }
        return Optional.of(currentPosition + STEP);
    }

    @Override
    public Optional<Integer> previous(List<Track> tracks, int currentPosition) {
        validatePosition(tracks, currentPosition);
        if (tracks.isEmpty()) {
            return Optional.empty();
        }
        if (currentPosition == NO_POSITION || currentPosition == FIRST_POSITION) {
            return Optional.of(tracks.size() - STEP);
        }
        return Optional.of(currentPosition - STEP);
    }

    private static void validatePosition(List<Track> tracks, int currentPosition) {
        if (tracks == null) {
            throw new IllegalArgumentException("Tracks must not be null");
        }
        if (currentPosition < NO_POSITION || currentPosition >= tracks.size()) {
            throw new IllegalArgumentException("Current position is outside the track list");
        }
    }
}
