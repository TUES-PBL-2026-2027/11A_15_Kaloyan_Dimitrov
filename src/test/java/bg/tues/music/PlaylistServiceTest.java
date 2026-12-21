package bg.tues.music;

import bg.tues.music.model.Playlist;
import bg.tues.music.model.Song;
import bg.tues.music.model.Track;
import bg.tues.music.repository.PlaylistRepository;
import bg.tues.music.repository.TrackRepository;
import bg.tues.music.service.InvalidInputException;
import bg.tues.music.service.PlaylistNotFoundException;
import bg.tues.music.service.PlaylistService;
import bg.tues.music.service.TrackNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PlaylistServiceTest {
    private static final long PLAYLIST_ID = 11L;
    private static final long TRACK_ID = 21L;

    @Mock
    private PlaylistRepository playlistRepository;

    @Mock
    private TrackRepository trackRepository;

    private PlaylistService playlistService;

    @BeforeEach
    void setUp() {
        playlistService = new PlaylistService(playlistRepository, trackRepository);
    }

    @Test
    void createPlaylistTrimsNameAndSavesPlaylist() {
        Playlist saved = new Playlist("Favorites");
        when(playlistRepository.existsByName("Favorites")).thenReturn(false);
        when(playlistRepository.save(org.mockito.ArgumentMatchers.any(Playlist.class))).thenReturn(saved);

        Playlist result = playlistService.createPlaylist("  Favorites  ");

        assertSame(saved, result);
        assertEquals("Favorites", result.getName());
        verify(playlistRepository).existsByName("Favorites");
    }

    @Test
    void createPlaylistRejectsBlankName() {
        InvalidInputException exception = assertThrows(
                InvalidInputException.class,
                () -> playlistService.createPlaylist(" \t "));

        assertEquals("Playlist name must not be blank", exception.getMessage());
        verifyNoInteractions(playlistRepository, trackRepository);
    }

    @Test
    void createPlaylistRejectsDuplicateName() {
        when(playlistRepository.existsByName("Favorites")).thenReturn(true);

        InvalidInputException exception = assertThrows(
                InvalidInputException.class,
                () -> playlistService.createPlaylist(" Favorites "));

        assertEquals("Playlist name already exists: Favorites", exception.getMessage());
        verify(playlistRepository).existsByName("Favorites");
    }

    @Test
    void getPlaylistReturnsPlaylistAndReportsUnknownId() {
        Playlist playlist = new Playlist("Favorites");
        when(playlistRepository.findById(PLAYLIST_ID)).thenReturn(Optional.of(playlist));

        assertSame(playlist, playlistService.getPlaylist(PLAYLIST_ID));

        when(playlistRepository.findById(99L)).thenReturn(Optional.empty());
        PlaylistNotFoundException exception = assertThrows(
                PlaylistNotFoundException.class,
                () -> playlistService.getPlaylist(99L));
        assertEquals("Playlist with id 99 was not found", exception.getMessage());
    }

    @Test
    void listPlaylistsReturnsRepositoryResults() {
        List<Playlist> playlists = List.of(new Playlist("Favorites"));
        when(playlistRepository.findAll()).thenReturn(playlists);

        assertSame(playlists, playlistService.listPlaylists());
    }

    @Test
    void deletePlaylistDeletesExistingAndRejectsUnknownPlaylist() {
        when(playlistRepository.existsById(PLAYLIST_ID)).thenReturn(true);
        playlistService.deletePlaylist(PLAYLIST_ID);
        verify(playlistRepository).deleteById(PLAYLIST_ID);

        when(playlistRepository.existsById(99L)).thenReturn(false);
        assertThrows(PlaylistNotFoundException.class, () -> playlistService.deletePlaylist(99L));
    }

    @Test
    void addTrackAllowsTheSameTrackTwice() {
        Playlist playlist = new Playlist("Favorites");
        Track track = new Song("Song", "Artist", 120, "song.wav");
        when(playlistRepository.findById(PLAYLIST_ID)).thenReturn(Optional.of(playlist));
        when(trackRepository.findById(TRACK_ID)).thenReturn(Optional.of(track));
        when(playlistRepository.save(playlist)).thenReturn(playlist);

        playlistService.addTrack(PLAYLIST_ID, TRACK_ID);
        playlistService.addTrack(PLAYLIST_ID, TRACK_ID);

        assertEquals(List.of(track, track), playlist.getTracks());
        verify(playlistRepository, org.mockito.Mockito.times(2)).save(playlist);
    }

    @Test
    void addTrackRejectsUnknownPlaylistAndTrack() {
        when(playlistRepository.findById(PLAYLIST_ID)).thenReturn(Optional.empty());
        assertThrows(PlaylistNotFoundException.class, () -> playlistService.addTrack(PLAYLIST_ID, TRACK_ID));

        Playlist playlist = new Playlist("Favorites");
        when(playlistRepository.findById(PLAYLIST_ID)).thenReturn(Optional.of(playlist));
        when(trackRepository.findById(TRACK_ID)).thenReturn(Optional.empty());
        TrackNotFoundException exception = assertThrows(
                TrackNotFoundException.class,
                () -> playlistService.addTrack(PLAYLIST_ID, TRACK_ID));
        assertEquals("Track with id 21 was not found", exception.getMessage());
    }

    @Test
    void removeTrackRejectsNegativeAndPastEndPositions() {
        Playlist playlist = new Playlist("Favorites");
        playlist.addTrack(new Song("Song", "Artist", 120, "song.wav"));
        when(playlistRepository.findById(PLAYLIST_ID)).thenReturn(Optional.of(playlist));

        assertThrows(InvalidInputException.class, () -> playlistService.removeTrack(PLAYLIST_ID, -1));
        assertThrows(InvalidInputException.class, () -> playlistService.removeTrack(PLAYLIST_ID, 1));
    }

    @Test
    void removeTrackByPositionPreservesRemainingOrder() {
        Playlist playlist = new Playlist("Favorites");
        Track first = new Song("First", "Artist", 120, "first.wav");
        Track middle = new Song("Middle", "Artist", 120, "middle.wav");
        Track last = new Song("Last", "Artist", 120, "last.wav");
        playlist.addTrack(first);
        playlist.addTrack(middle);
        playlist.addTrack(last);
        when(playlistRepository.findById(PLAYLIST_ID)).thenReturn(Optional.of(playlist));
        when(playlistRepository.save(playlist)).thenReturn(playlist);

        Playlist result = playlistService.removeTrack(PLAYLIST_ID, 1);

        assertSame(playlist, result);
        assertEquals(List.of(first, last), result.getTracks());
    }
}
