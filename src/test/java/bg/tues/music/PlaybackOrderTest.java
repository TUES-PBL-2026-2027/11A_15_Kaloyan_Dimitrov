package bg.tues.music;

import bg.tues.music.model.Song;
import bg.tues.music.model.Track;
import bg.tues.music.service.PlaybackOrder;
import bg.tues.music.service.RepeatOrder;
import bg.tues.music.service.SequentialOrder;
import bg.tues.music.service.ShuffleOrder;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlaybackOrderTest {
    private static final int NO_POSITION = -1;
    private static final int FIRST_POSITION = 0;

    private final List<Track> tracks = List.of(
            new Song("First", "Artist", 120, "first.wav"),
            new Song("Second", "Artist", 120, "second.wav"),
            new Song("Third", "Artist", 120, "third.wav"));

    @Test
    void sequentialMovesBothDirectionsAndStopsAtBoundaries() {
        PlaybackOrder order = new SequentialOrder();

        assertPosition(order.next(tracks, NO_POSITION), FIRST_POSITION);
        assertPosition(order.next(tracks, 0), 1);
        assertPosition(order.next(tracks, 2), null);
        assertPosition(order.previous(tracks, 2), 1);
        assertPosition(order.previous(tracks, FIRST_POSITION), null);
    }

    @Test
    void sequentialReturnsEmptyForEmptyAndOneTrackLists() {
        PlaybackOrder order = new SequentialOrder();
        List<Track> oneTrack = tracks.subList(0, 1);

        assertPosition(order.next(List.of(), NO_POSITION), null);
        assertPosition(order.previous(List.of(), NO_POSITION), null);
        assertPosition(order.next(oneTrack, NO_POSITION), FIRST_POSITION);
        assertPosition(order.next(oneTrack, FIRST_POSITION), null);
        assertPosition(order.previous(oneTrack, FIRST_POSITION), null);
    }

    @Test
    void repeatWrapsAtBothEnds() {
        PlaybackOrder order = new RepeatOrder();

        assertPosition(order.next(tracks, 2), FIRST_POSITION);
        assertPosition(order.previous(tracks, FIRST_POSITION), 2);
        assertPosition(order.next(tracks, NO_POSITION), FIRST_POSITION);
        assertPosition(order.previous(tracks, NO_POSITION), 2);
    }

    @Test
    void repeatWorksWithOneTrackAndReturnsEmptyForEmptyList() {
        PlaybackOrder order = new RepeatOrder();
        List<Track> oneTrack = tracks.subList(0, 1);

        assertPosition(order.next(oneTrack, FIRST_POSITION), FIRST_POSITION);
        assertPosition(order.previous(oneTrack, FIRST_POSITION), FIRST_POSITION);
        assertPosition(order.next(List.of(), NO_POSITION), null);
        assertPosition(order.previous(List.of(), NO_POSITION), null);
    }

    @Test
    void shufflePlaysEachPositionOnceBeforeStartingAnotherCycle() {
        PlaybackOrder order = new ShuffleOrder(new Random(31));
        List<Integer> playedPositions = new ArrayList<>();
        int currentPosition = NO_POSITION;

        for (int turn = FIRST_POSITION; turn < tracks.size(); turn++) {
            Optional<Integer> nextPosition = order.next(tracks, currentPosition);
            assertTrue(nextPosition.isPresent());
            currentPosition = nextPosition.orElseThrow();
            playedPositions.add(currentPosition);
        }

        assertEquals(tracks.size(), playedPositions.stream().distinct().count());

        int nextCyclePosition = order.next(tracks, currentPosition).orElseThrow();
        assertFalse(nextCyclePosition == currentPosition);
    }

    @Test
    void shufflePreviousMovesBackWithinItsCycleAndStopsAtTheFirstPosition() {
        PlaybackOrder order = new ShuffleOrder(new Random(7));
        int first = order.next(tracks, NO_POSITION).orElseThrow();
        int second = order.next(tracks, first).orElseThrow();

        assertPosition(order.previous(tracks, second), first);
        assertPosition(order.previous(tracks, first), null);
    }

    @Test
    void shuffleHandlesOneTrackAndEmptyLists() {
        PlaybackOrder order = new ShuffleOrder(new Random(1));
        List<Track> oneTrack = tracks.subList(0, 1);

        assertPosition(order.next(oneTrack, NO_POSITION), FIRST_POSITION);
        assertPosition(order.next(oneTrack, FIRST_POSITION), FIRST_POSITION);
        assertPosition(order.previous(oneTrack, FIRST_POSITION), null);
        assertPosition(order.next(List.of(), NO_POSITION), null);
        assertPosition(order.previous(List.of(), NO_POSITION), null);
    }

    @Test
    void ordersRejectNullListsAndOutOfRangePositions() {
        List<PlaybackOrder> orders = List.of(
                new SequentialOrder(),
                new RepeatOrder(),
                new ShuffleOrder(new Random(2)));
        for (PlaybackOrder order : orders) {
            assertThrows(IllegalArgumentException.class, () -> order.next(null, NO_POSITION));
            assertThrows(IllegalArgumentException.class, () -> order.next(tracks, tracks.size()));
            assertThrows(IllegalArgumentException.class, () -> order.previous(tracks, -2));
        }
    }

    private static void assertPosition(Optional<Integer> actual, Integer expected) {
        if (expected == null) {
            assertTrue(actual.isEmpty());
        } else {
            assertEquals(Optional.of(expected), actual);
        }
    }
}
