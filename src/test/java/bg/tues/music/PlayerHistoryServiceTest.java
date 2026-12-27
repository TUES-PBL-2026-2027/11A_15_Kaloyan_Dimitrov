package bg.tues.music;

import bg.tues.music.model.HistoryEntry;
import bg.tues.music.model.Playlist;
import bg.tues.music.model.Song;
import bg.tues.music.model.Track;
import bg.tues.music.repository.HistoryRepository;
import bg.tues.music.repository.UserRepository;
import bg.tues.music.model.User;
import bg.tues.music.service.CurrentUser;
import bg.tues.music.service.EmptyPlaylistException;
import bg.tues.music.service.HistoryService;
import bg.tues.music.service.Player;
import bg.tues.music.service.RepeatOrder;
import bg.tues.music.service.SequentialOrder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PlayerHistoryServiceTest {
    private static final Instant PLAYED_AT = Instant.parse("2026-12-22T16:00:00Z");
    private static final long USER_ID = 7L;

    @Mock
    private HistoryRepository historyRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CurrentUser currentUser;

    private HistoryService historyService;
    private Player player;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(PLAYED_AT, ZoneOffset.UTC);
        historyService = new HistoryService(historyRepository, fixedClock, userRepository, currentUser);
        org.mockito.Mockito.lenient().when(currentUser.getId()).thenReturn(USER_ID);
        org.mockito.Mockito.lenient().when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(new User("user_a", "hash")));
        player = new Player(new SequentialOrder());
        player.addListener(historyService);
    }

    @Test
    void playingTrackSavesHistoryEntryWithClockTime() {
        Track track = new Song("Track", "Artist", 120, "track.wav");

        player.play(track);

        ArgumentCaptor<HistoryEntry> entryCaptor = ArgumentCaptor.forClass(HistoryEntry.class);
        verify(historyRepository).save(entryCaptor.capture());
        assertSame(track, entryCaptor.getValue().getTrack());
        assertEquals(PLAYED_AT, entryCaptor.getValue().getPlayedAt());
        assertEquals(track, player.getCurrentTrack().orElseThrow());
    }

    @Test
    void advancingToNextTrackSavesAnotherHistoryEntry() {
        Track first = new Song("First", "Artist", 120, "first.wav");
        Track second = new Song("Second", "Artist", 120, "second.wav");
        Playlist playlist = new Playlist("Queue");
        playlist.addTrack(first);
        playlist.addTrack(second);

        player.playPlaylist(playlist);
        assertEquals(second, player.next().orElseThrow());

        ArgumentCaptor<HistoryEntry> entryCaptor = ArgumentCaptor.forClass(HistoryEntry.class);
        verify(historyRepository, org.mockito.Mockito.times(2)).save(entryCaptor.capture());
        assertEquals(List.of(first, second),
                entryCaptor.getAllValues().stream().map(HistoryEntry::getTrack).toList());
        assertEquals(List.of(PLAYED_AT, PLAYED_AT),
                entryCaptor.getAllValues().stream().map(HistoryEntry::getPlayedAt).toList());
    }

    @Test
    void playingEmptyPlaylistThrowsWithoutSavingHistory() {
        Playlist emptyPlaylist = new Playlist("Empty");

        assertThrows(
                EmptyPlaylistException.class,
                () -> player.playPlaylist(emptyPlaylist));

        verifyNoInteractions(historyRepository);
    }

    @Test
    void playbackOrderCanBeChangedWhilePlaying() {
        Track first = new Song("First", "Artist", 120, "first.wav");
        Track second = new Song("Second", "Artist", 120, "second.wav");
        Playlist playlist = new Playlist("Queue");
        playlist.addTrack(first);
        playlist.addTrack(second);
        player.playPlaylist(playlist);

        player.setPlaybackOrder(new RepeatOrder());

        assertEquals(second, player.previous().orElseThrow());
        verify(historyRepository, org.mockito.Mockito.times(2)).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void listHistoryUsesNewestFirstRepositoryOrder() {
        List<HistoryEntry> newestFirst = List.of(
                new HistoryEntry(new Song("New", "Artist", 120, "new.wav"), PLAYED_AT),
                new HistoryEntry(new Song("Old", "Artist", 120, "old.wav"), PLAYED_AT.minusSeconds(60)));
        when(historyRepository.findAllByUserIdOrderByPlayedAtDesc(USER_ID)).thenReturn(newestFirst);

        assertSame(newestFirst, historyService.listHistory());
        verify(historyRepository).findAllByUserIdOrderByPlayedAtDesc(USER_ID);
    }

    @Test
    void playingTrackRecordsItForSignedInUserAndListingUsesOnlyThatUser() {
        HistoryService ownedHistoryService =
                new HistoryService(historyRepository, Clock.fixed(PLAYED_AT, ZoneOffset.UTC),
                        userRepository, currentUser);
        User user = new User("user_a", "hash");
        Track track = new Song("Owned", "Artist", 120, "owned.wav");
        when(currentUser.getId()).thenReturn(7L);
        when(userRepository.findById(7L)).thenReturn(java.util.Optional.of(user));

        ownedHistoryService.onTrackStarted(track);

        ArgumentCaptor<HistoryEntry> captor = ArgumentCaptor.forClass(HistoryEntry.class);
        verify(historyRepository).save(captor.capture());
        assertSame(user, captor.getValue().getUser());
        assertSame(track, captor.getValue().getTrack());

        ownedHistoryService.listHistory();
        verify(historyRepository).findAllByUserIdOrderByPlayedAtDesc(7L);
    }
}
