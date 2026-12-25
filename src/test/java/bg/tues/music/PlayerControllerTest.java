package bg.tues.music;

import bg.tues.music.model.Playlist;
import bg.tues.music.model.Song;
import bg.tues.music.model.Track;
import bg.tues.music.service.EmptyPlaylistException;
import bg.tues.music.service.LibraryService;
import bg.tues.music.service.PlaybackOrderType;
import bg.tues.music.service.Player;
import bg.tues.music.service.PlaylistNotFoundException;
import bg.tues.music.service.PlaylistService;
import bg.tues.music.service.TrackNotFoundException;
import bg.tues.music.web.PlayerController;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PlayerController.class)
@AutoConfigureMockMvc(addFilters = false)
class PlayerControllerTest {
    private static final long TRACK_ID = 17L;
    private static final long PLAYLIST_ID = 11L;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LibraryService libraryService;

    @MockitoBean
    private PlaylistService playlistService;

    @MockitoBean
    private Player player;

    @BeforeEach
    void setUp() {
        when(player.getCurrentTrack()).thenReturn(Optional.empty());
        when(player.getQueue()).thenReturn(List.of());
        when(player.getPlaybackOrderType()).thenReturn(PlaybackOrderType.SEQUENTIAL);
    }

    @Test
    void playTrackReturnsPlayerState() throws Exception {
        Track first = song("First");
        Track track = song("Track");
        Track third = song("Third");
        when(libraryService.getById(TRACK_ID)).thenReturn(track);
        when(libraryService.listAll()).thenReturn(List.of(first, track, third));
        setPlayerState(track, List.of(first, track, third), PlaybackOrderType.SEQUENTIAL);

        mockMvc.perform(post("/api/player/play-track/{trackId}", TRACK_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentTrack.title").value("Track"))
                .andExpect(jsonPath("$.order").value("SEQUENTIAL"))
                .andExpect(jsonPath("$.queue.length()").value(3))
                .andExpect(jsonPath("$.queue[1].title").value("Track"));

        verify(player).playQueue(List.of(first, track, third), track);
    }

    @Test
    void unknownTrackReturnsNotFound() throws Exception {
        when(libraryService.getById(TRACK_ID)).thenThrow(new TrackNotFoundException(TRACK_ID));

        mockMvc.perform(post("/api/player/play-track/{trackId}", TRACK_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Track with id 17 was not found"));
    }

    @Test
    void playPlaylistReturnsPlayerState() throws Exception {
        Track track = song("Playlist track");
        Playlist playlist = new Playlist("Favorites");
        playlist.addTrack(track);
        when(playlistService.getPlaylist(PLAYLIST_ID)).thenReturn(playlist);
        setPlayerState(track, List.of(track), PlaybackOrderType.SEQUENTIAL);

        mockMvc.perform(post("/api/player/play-playlist/{playlistId}", PLAYLIST_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentTrack.title").value("Playlist track"))
                .andExpect(jsonPath("$.queue[0].title").value("Playlist track"));

        verify(player).playPlaylist(playlist);
    }

    @Test
    void emptyPlaylistReturnsConflict() throws Exception {
        Playlist playlist = new Playlist("Empty");
        when(playlistService.getPlaylist(PLAYLIST_ID)).thenReturn(playlist);
        doThrow(new EmptyPlaylistException()).when(player).playPlaylist(playlist);

        mockMvc.perform(post("/api/player/play-playlist/{playlistId}", PLAYLIST_ID))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value("The playlist has no tracks"));
    }

    @Test
    void unknownPlaylistReturnsNotFound() throws Exception {
        when(playlistService.getPlaylist(PLAYLIST_ID))
                .thenThrow(new PlaylistNotFoundException(PLAYLIST_ID));

        mockMvc.perform(post("/api/player/play-playlist/{playlistId}", PLAYLIST_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Playlist with id 11 was not found"));
    }

    @Test
    void nextAndPreviousReturnCurrentPlayerState() throws Exception {
        Track track = song("Current");
        setPlayerState(track, List.of(track), PlaybackOrderType.REPEAT);

        mockMvc.perform(post("/api/player/next"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentTrack.title").value("Current"))
                .andExpect(jsonPath("$.order").value("REPEAT"));
        mockMvc.perform(post("/api/player/previous"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentTrack.title").value("Current"));

        verify(player).next();
        verify(player).previous();
    }

    @Test
    void putOrderChangesPlaybackOrderAndReturnsState() throws Exception {
        Track track = song("Current");
        setPlayerState(track, List.of(track), PlaybackOrderType.SHUFFLE);

        mockMvc.perform(put("/api/player/order")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"order":"SHUFFLE"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.order").value("SHUFFLE"))
                .andExpect(jsonPath("$.currentTrack.title").value("Current"));

        verify(player).setPlaybackOrder(argThat(order -> order.type() == PlaybackOrderType.SHUFFLE));
    }

    @Test
    void getPlayerReturnsCurrentTrackOrderAndQueue() throws Exception {
        Track current = song("Current");
        Track queued = song("Queued");
        setPlayerState(current, List.of(current, queued), PlaybackOrderType.SEQUENTIAL);

        mockMvc.perform(get("/api/player"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentTrack.title").value("Current"))
                .andExpect(jsonPath("$.order").value("SEQUENTIAL"))
                .andExpect(jsonPath("$.queue.length()").value(2))
                .andExpect(jsonPath("$.queue[1].title").value("Queued"));
    }

    private void setPlayerState(Track current, List<Track> queue, PlaybackOrderType order) {
        when(player.getCurrentTrack()).thenReturn(Optional.of(current));
        when(player.getQueue()).thenReturn(queue);
        when(player.getPlaybackOrderType()).thenReturn(order);
    }

    private static Track song(String title) {
        return new Song(title, "Artist", 120, title.toLowerCase() + ".wav");
    }
}
