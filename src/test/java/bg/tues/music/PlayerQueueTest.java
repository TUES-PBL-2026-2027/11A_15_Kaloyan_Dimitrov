package bg.tues.music;

import bg.tues.music.model.Song;
import bg.tues.music.model.Track;
import bg.tues.music.service.Player;
import bg.tues.music.service.PlaybackOrderType;
import bg.tues.music.service.SequentialOrder;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerQueueTest {
    @Test
    void playingLibraryTrackKeepsWholeQueueAndNavigatesFromSelectedTrack() {
        Track first = new Song("First", "Artist", 120, "first.wav");
        Track selected = new Song("Selected", "Artist", 120, "selected.wav");
        Track third = new Song("Third", "Artist", 120, "third.wav");
        Player player = new Player(new SequentialOrder());

        player.playQueue(List.of(first, selected, third), selected);

        assertEquals(selected, player.getCurrentTrack().orElseThrow());
        assertEquals(List.of(first, selected, third), player.getQueue());
        assertEquals(third, player.next().orElseThrow());
        assertEquals(selected, player.previous().orElseThrow());
    }

    @Test
    void changingOrderControlsBoundaryNavigation() {
        Track track = new Song("Track", "Artist", 120, "track.wav");
        Player player = new Player(new SequentialOrder());
        player.play(track);

        assertTrue(player.next().isEmpty());
        player.setPlaybackOrderType(PlaybackOrderType.REPEAT);
        assertEquals(track, player.next().orElseThrow());
    }
}
