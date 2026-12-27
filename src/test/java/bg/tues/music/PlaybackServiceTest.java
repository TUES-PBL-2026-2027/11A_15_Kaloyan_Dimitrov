package bg.tues.music;

import bg.tues.music.model.Playlist;
import bg.tues.music.model.Song;
import bg.tues.music.model.Track;
import bg.tues.music.service.LibraryService;
import bg.tues.music.service.PlaybackOrderType;
import bg.tues.music.service.PlaybackService;
import bg.tues.music.service.Player;
import bg.tues.music.service.PlaylistService;
import bg.tues.music.service.SequentialOrder;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PlaybackServiceTest {
    @Test
    void playingTrackStartsTheSelectedTrackInTheLibraryQueue() {
        LibraryService library = mock(LibraryService.class);
        PlaylistService playlists = mock(PlaylistService.class);
        Player player = new Player(new SequentialOrder());
        PlaybackService playback = new PlaybackService(library, playlists, player);
        Track first = new Song("First", "Artist", 120, "first.wav");
        Track selected = new Song("Selected", "Artist", 120, "selected.wav");
        when(library.listAll()).thenReturn(List.of(first, selected));
        when(library.getById(2L)).thenReturn(selected);

        playback.playTrack(2L);

        assertEquals(List.of(first, selected), player.getQueue());
        assertEquals(selected, player.getCurrentTrack().orElseThrow());
    }

    @Test
    void navigationReportsStartsEvenWhenConsecutiveEntriesAreTheSameTrack() {
        LibraryService library = mock(LibraryService.class);
        PlaylistService playlists = mock(PlaylistService.class);
        Player player = new Player(new SequentialOrder());
        PlaybackService playback = new PlaybackService(library, playlists, player);
        Track track = new Song("Repeated", "Artist", 120, "track.wav");
        Playlist playlist = new Playlist("Favorites");
        playlist.addTrack(track);
        playlist.addTrack(track);
        when(playlists.getPlaylist(1L)).thenReturn(playlist);

        playback.playPlaylist(1L);
        assertTrue(playback.next());
        assertFalse(playback.next());
        assertTrue(playback.previous());
        assertFalse(playback.previous());

        playback.setOrder(PlaybackOrderType.REPEAT);
        assertTrue(playback.previous());
        assertEquals(PlaybackOrderType.REPEAT, playback.getPlayer().getPlaybackOrderType());
    }
}
