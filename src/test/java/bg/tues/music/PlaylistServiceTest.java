package bg.tues.music;

import bg.tues.music.model.Playlist;
import bg.tues.music.model.Song;
import bg.tues.music.model.Track;
import bg.tues.music.repository.PlaylistRepository;
import bg.tues.music.repository.TrackRepository;
import bg.tues.music.repository.UserRepository;
import bg.tues.music.model.User;
import bg.tues.music.service.CurrentUser;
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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PlaylistServiceTest {
    private static final long PLAYLIST_ID = 11L;
    private static final long TRACK_ID = 21L;
    private static final long USER_ID = 7L;

    @Mock
    private PlaylistRepository playlistRepository;

    @Mock
    private TrackRepository trackRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CurrentUser currentUser;

    private PlaylistService playlistService;

    @BeforeEach
    void setUp() {
        playlistService = new PlaylistService(playlistRepository, trackRepository, userRepository, currentUser);
        org.mockito.Mockito.lenient().when(currentUser.getId()).thenReturn(USER_ID);
        org.mockito.Mockito.lenient().when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(new User("user_a", "hash")));
    }

    @Test
    void signedInUserOnlyGetsOwnPlaylistsAndOwnsCreatedPlaylist() {
        PlaylistService ownedService =
                new PlaylistService(playlistRepository, trackRepository, userRepository, currentUser);
        User userA = new User("user_a", "hash");
        when(currentUser.getId()).thenReturn(7L);
        when(userRepository.findById(7L)).thenReturn(Optional.of(userA));
        when(playlistRepository.existsByUserIdAndName(7L, "Favorites")).thenReturn(false);
        when(playlistRepository.save(org.mockito.ArgumentMatchers.any(Playlist.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Playlist created = ownedService.createPlaylist("Favorites");
        assertSame(userA, created.getUser());
        verify(playlistRepository).existsByUserIdAndName(7L, "Favorites");
    }

    @Test
    void signedInUserCannotReadChangeOrDeleteAnotherUsersPlaylist() {
        PlaylistService ownedService =
                new PlaylistService(playlistRepository, trackRepository, userRepository, currentUser);
        when(currentUser.getId()).thenReturn(7L);
        when(playlistRepository.findByIdAndUserId(22L, 7L)).thenReturn(Optional.empty());
        when(playlistRepository.existsByIdAndUserId(22L, 7L)).thenReturn(false);

        assertThrows(PlaylistNotFoundException.class,
                () -> ownedService.getPlaylist(22L));
        assertThrows(PlaylistNotFoundException.class,
                () -> ownedService.addTrack(22L, TRACK_ID));
        assertThrows(PlaylistNotFoundException.class,
                () -> ownedService.removeTrack(22L, 0));
        assertThrows(PlaylistNotFoundException.class,
                () -> ownedService.deletePlaylist(22L));
        verify(trackRepository, org.mockito.Mockito.never()).findById(org.mockito.ArgumentMatchers.anyLong());
    }

    @Test
    void createPlaylistTrimsNameAndSavesPlaylist() {
        Playlist saved = new Playlist("Favorites");
        when(playlistRepository.existsByUserIdAndName(USER_ID, "Favorites")).thenReturn(false);
        when(playlistRepository.save(org.mockito.ArgumentMatchers.any(Playlist.class))).thenReturn(saved);

        Playlist result = playlistService.createPlaylist("  Favorites  ");

        assertSame(saved, result);
        assertEquals("Favorites", result.getName());
        verify(playlistRepository).existsByUserIdAndName(USER_ID, "Favorites");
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
        when(playlistRepository.existsByUserIdAndName(USER_ID, "Favorites")).thenReturn(true);

        InvalidInputException exception = assertThrows(
                InvalidInputException.class,
                () -> playlistService.createPlaylist(" Favorites "));

        assertEquals("Playlist name already exists: Favorites", exception.getMessage());
        verify(playlistRepository).existsByUserIdAndName(USER_ID, "Favorites");
    }

    @Test
    void getPlaylistReturnsPlaylistAndReportsUnknownId() {
        Playlist playlist = new Playlist("Favorites");
        when(playlistRepository.findByIdAndUserId(PLAYLIST_ID, USER_ID)).thenReturn(Optional.of(playlist));

        assertSame(playlist, playlistService.getPlaylist(PLAYLIST_ID));

        when(playlistRepository.findByIdAndUserId(99L, USER_ID)).thenReturn(Optional.empty());
        PlaylistNotFoundException exception = assertThrows(
                PlaylistNotFoundException.class,
                () -> playlistService.getPlaylist(99L));
        assertEquals("Playlist with id 99 was not found", exception.getMessage());
    }

    @Test
    void listPlaylistsReturnsRepositoryResults() {
        List<Playlist> playlists = List.of(new Playlist("Favorites"));
        when(playlistRepository.findAllByUserId(USER_ID)).thenReturn(playlists);

        assertSame(playlists, playlistService.listPlaylists());
    }

    @Test
    void deletePlaylistDeletesExistingAndRejectsUnknownPlaylist() {
        when(playlistRepository.existsByIdAndUserId(PLAYLIST_ID, USER_ID)).thenReturn(true);
        playlistService.deletePlaylist(PLAYLIST_ID);
        verify(playlistRepository).deleteById(PLAYLIST_ID);

        when(playlistRepository.existsByIdAndUserId(99L, USER_ID)).thenReturn(false);
        assertThrows(PlaylistNotFoundException.class, () -> playlistService.deletePlaylist(99L));
    }

    @Test
    void addTrackRejectsTrackAlreadyInPlaylist() {
        Playlist playlist = new Playlist("Favorites");
        Track existing = mock(Track.class);
        when(existing.getId()).thenReturn(TRACK_ID);
        playlist.addTrack(existing);
        when(playlistRepository.findLockedByIdAndUserId(PLAYLIST_ID, USER_ID)).thenReturn(Optional.of(playlist));

        InvalidInputException error = assertThrows(
                InvalidInputException.class, () -> playlistService.addTrack(PLAYLIST_ID, TRACK_ID));

        assertEquals("This track is already in the playlist", error.getMessage());
        assertEquals(List.of(existing), playlist.getTracks());
        verify(playlistRepository, never()).save(playlist);
        verifyNoInteractions(trackRepository);
    }

    @Test
    void addTrackAllowsAnotherTrack() {
        Playlist playlist = new Playlist("Favorites");
        Track existing = mock(Track.class);
        when(existing.getId()).thenReturn(TRACK_ID + 1);
        playlist.addTrack(existing);
        Track track = new Song("Song", "Artist", 120, "song.wav");
        when(playlistRepository.findLockedByIdAndUserId(PLAYLIST_ID, USER_ID)).thenReturn(Optional.of(playlist));
        when(trackRepository.findById(TRACK_ID)).thenReturn(Optional.of(track));
        when(playlistRepository.save(playlist)).thenReturn(playlist);

        assertSame(playlist, playlistService.addTrack(PLAYLIST_ID, TRACK_ID));
        assertEquals(List.of(existing, track), playlist.getTracks());
    }

    @Test
    void addTrackRejectsUnknownPlaylistAndTrack() {
        when(playlistRepository.findLockedByIdAndUserId(PLAYLIST_ID, USER_ID)).thenReturn(Optional.empty());
        assertThrows(PlaylistNotFoundException.class, () -> playlistService.addTrack(PLAYLIST_ID, TRACK_ID));

        Playlist playlist = new Playlist("Favorites");
        when(playlistRepository.findLockedByIdAndUserId(PLAYLIST_ID, USER_ID)).thenReturn(Optional.of(playlist));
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
        when(playlistRepository.findByIdAndUserId(PLAYLIST_ID, USER_ID)).thenReturn(Optional.of(playlist));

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
        when(playlistRepository.findByIdAndUserId(PLAYLIST_ID, USER_ID)).thenReturn(Optional.of(playlist));
        when(playlistRepository.save(playlist)).thenReturn(playlist);

        Playlist result = playlistService.removeTrack(PLAYLIST_ID, 1);

        assertSame(playlist, result);
        assertEquals(List.of(first, last), result.getTracks());
    }
}
