package bg.tues.music.service;

import bg.tues.music.model.Track;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;

public class ShuffleOrder implements PlaybackOrder {
    private static final int NO_POSITION = -1;
    private static final int FIRST_POSITION = 0;
    private static final int STEP = 1;

    private final Random random;
    private List<Track> sourceTracks = List.of();
    private List<Integer> shuffledPositions = List.of();
    private int cursor = NO_POSITION;

    public ShuffleOrder(Random random) {
        if (random == null) {
            throw new IllegalArgumentException("Random must not be null");
        }
        this.random = random;
    }

    @Override
    public PlaybackOrderType type() {
        return PlaybackOrderType.SHUFFLE;
    }

    @Override
    public Optional<Integer> next(List<Track> tracks, int currentPosition) {
        validatePosition(tracks, currentPosition);
        if (tracks.isEmpty()) {
            reset();
            return Optional.empty();
        }
        if (!sameTracks(tracks)) {
            startCycle(tracks);
        }
        synchronizeCursor(currentPosition);

        if (cursor == shuffledPositions.size() - STEP) {
            startCycle(tracks);
            avoidImmediateRepeat(currentPosition);
        }
        cursor++;
        return Optional.of(shuffledPositions.get(cursor));
    }

    @Override
    public Optional<Integer> previous(List<Track> tracks, int currentPosition) {
        validatePosition(tracks, currentPosition);
        if (tracks.isEmpty()) {
            reset();
            return Optional.empty();
        }
        if (!sameTracks(tracks)) {
            startCycle(tracks);
        }
        synchronizeCursor(currentPosition);
        if (cursor <= FIRST_POSITION) {
            return Optional.empty();
        }
        cursor--;
        return Optional.of(shuffledPositions.get(cursor));
    }

    private void startCycle(List<Track> tracks) {
        sourceTracks = List.copyOf(tracks);
        List<Integer> positions = new ArrayList<>(tracks.size());
        for (int position = FIRST_POSITION; position < tracks.size(); position++) {
            positions.add(position);
        }
        for (int position = positions.size() - STEP; position > FIRST_POSITION; position--) {
            int swapPosition = random.nextInt(position + STEP);
            Integer current = positions.get(position);
            positions.set(position, positions.get(swapPosition));
            positions.set(swapPosition, current);
        }
        shuffledPositions = positions;
        cursor = NO_POSITION;
    }

    private void synchronizeCursor(int currentPosition) {
        if (currentPosition == NO_POSITION) {
            cursor = NO_POSITION;
            return;
        }
        int foundPosition = shuffledPositions.indexOf(currentPosition);
        if (foundPosition >= FIRST_POSITION) {
            cursor = foundPosition;
        }
    }

    private void avoidImmediateRepeat(int previousPosition) {
        if (shuffledPositions.size() > STEP
                && shuffledPositions.get(FIRST_POSITION) == previousPosition) {
            Integer first = shuffledPositions.get(FIRST_POSITION);
            shuffledPositions.set(FIRST_POSITION, shuffledPositions.get(STEP));
            shuffledPositions.set(STEP, first);
        }
    }

    private boolean sameTracks(List<Track> tracks) {
        if (sourceTracks.size() != tracks.size()) {
            return false;
        }
        for (int position = FIRST_POSITION; position < tracks.size(); position++) {
            if (sourceTracks.get(position) != tracks.get(position)) {
                return false;
            }
        }
        return true;
    }

    private void reset() {
        sourceTracks = List.of();
        shuffledPositions = List.of();
        cursor = NO_POSITION;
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
