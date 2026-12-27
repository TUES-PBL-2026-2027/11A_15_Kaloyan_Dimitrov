package bg.tues.music;

import bg.tues.music.model.Playlist;
import bg.tues.music.model.Podcast;
import bg.tues.music.model.Song;
import bg.tues.music.service.InvalidInputException;
import bg.tues.music.service.PlaylistNotFoundException;
import bg.tues.music.service.PlaylistService;
import bg.tues.music.service.TrackNotFoundException;
import bg.tues.music.web.PlaylistController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PlaylistController.class)
@AutoConfigureMockMvc(addFilters = false)
class PlaylistControllerTest {
    private static final long PLAYLIST_ID = 11L;
    private static final long TRACK_ID = 21L;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PlaylistService playlistService;

    @Test
    void createPlaylistReturnsCreatedResponseAndLocation() throws Exception {
        Playlist createdPlaylist = mock(Playlist.class);
        when(createdPlaylist.getId()).thenReturn(PLAYLIST_ID);
        when(createdPlaylist.getName()).thenReturn("Favorites");
        when(createdPlaylist.getTracks()).thenReturn(List.of());
        when(playlistService.createPlaylist("Favorites")).thenReturn(createdPlaylist);

        mockMvc.perform(post("/api/playlists")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Favorites"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/playlists/11"))
                .andExpect(jsonPath("$.name").value("Favorites"))
                .andExpect(jsonPath("$.tracks").isArray())
                .andExpect(jsonPath("$.tracks").isEmpty());
    }

    @Test
    void blankPlaylistNameReturnsBadRequestProblem() throws Exception {
        when(playlistService.createPlaylist("   "))
                .thenThrow(new InvalidInputException("Playlist name must not be blank"));
        mockMvc.perform(post("/api/playlists")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"   "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value("Playlist name must not be blank"));
    }

    @Test
    void listPlaylistsReturnsPlaylistDtos() throws Exception {
        Playlist playlist = playlist("Favorites");
        playlist.addTrack(new Song("First", "Artist", 120, "first.wav"));
        when(playlistService.listPlaylists()).thenReturn(List.of(playlist));

        mockMvc.perform(get("/api/playlists"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Favorites"))
                .andExpect(jsonPath("$[0].tracks[0].title").value("First"))
                .andExpect(jsonPath("$[0].tracks[0].audioPath").doesNotExist());
    }

    @Test
    void getPlaylistIncludesTracksInOrder() throws Exception {
        Playlist playlist = playlist("Road Trip");
        playlist.addTrack(new Song("First", "Artist", 120, "first.wav"));
        playlist.addTrack(new Podcast("Second", "Host", 180, "second.wav"));
        when(playlistService.getPlaylist(PLAYLIST_ID)).thenReturn(playlist);

        mockMvc.perform(get("/api/playlists/{id}", PLAYLIST_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tracks.length()").value(2))
                .andExpect(jsonPath("$.tracks[0].title").value("First"))
                .andExpect(jsonPath("$.tracks[1].title").value("Second"));
    }

    @Test
    void unknownPlaylistReturnsNotFoundProblem() throws Exception {
        when(playlistService.getPlaylist(PLAYLIST_ID))
                .thenThrow(new PlaylistNotFoundException(PLAYLIST_ID));

        mockMvc.perform(get("/api/playlists/{id}", PLAYLIST_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Playlist with id 11 was not found"));
    }

    @Test
    void userACannotReadUserBPlaylist() throws Exception {
        when(playlistService.getPlaylist(22L))
                .thenThrow(new PlaylistNotFoundException(22L));

        mockMvc.perform(get("/api/playlists/{id}", 22L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Playlist with id 22 was not found"));
    }

    @Test
    void userACannotChangeUserBPlaylist() throws Exception {
        doThrow(new PlaylistNotFoundException(22L))
                .when(playlistService).addTrack(22L, TRACK_ID);

        mockMvc.perform(post("/api/playlists/{id}/tracks", 22L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"trackId\":21}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Playlist with id 22 was not found"));
    }

    @Test
    void userACannotDeleteUserBPlaylist() throws Exception {
        doThrow(new PlaylistNotFoundException(22L))
                .when(playlistService).deletePlaylist(22L);

        mockMvc.perform(delete("/api/playlists/{id}", 22L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Playlist with id 22 was not found"));
    }

    @Test
    void deletePlaylistReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/playlists/{id}", PLAYLIST_ID))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(playlistService).deletePlaylist(PLAYLIST_ID);
    }

    @Test
    void addTrackReturnsUpdatedPlaylistAndUnknownTrackReturnsNotFound() throws Exception {
        Playlist playlist = playlist("Favorites");
        playlist.addTrack(new Song("Added Song", "Artist", 120, "song.wav"));
        when(playlistService.addTrack(PLAYLIST_ID, TRACK_ID)).thenReturn(playlist);

        mockMvc.perform(post("/api/playlists/{id}/tracks", PLAYLIST_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"trackId":21}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tracks[0].title").value("Added Song"));

        when(playlistService.addTrack(PLAYLIST_ID, 404L))
                .thenThrow(new TrackNotFoundException(404L));
        mockMvc.perform(post("/api/playlists/{id}/tracks", PLAYLIST_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"trackId":404}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Track with id 404 was not found"));
    }

    @Test
    void addTrackRejectsInvalidRequestTrackId() throws Exception {
        mockMvc.perform(post("/api/playlists/{id}/tracks", PLAYLIST_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"trackId":0}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value("Track id must be positive"));
    }

    @Test
    void removeTrackReturnsNoContentAndUnknownPlaylistReturnsNotFound() throws Exception {
        mockMvc.perform(delete("/api/playlists/{id}/tracks/{position}", PLAYLIST_ID, 0))
                .andExpect(status().isNoContent());
        verify(playlistService).removeTrack(PLAYLIST_ID, 0);

        doThrow(new PlaylistNotFoundException(PLAYLIST_ID))
                .when(playlistService).removeTrack(PLAYLIST_ID, 8);
        mockMvc.perform(delete("/api/playlists/{id}/tracks/{position}", PLAYLIST_ID, 8))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Playlist with id 11 was not found"));
    }

    @Test
    void invalidTrackPositionReturnsBadRequestProblem() throws Exception {
        doThrow(new InvalidInputException("Track position is outside the playlist"))
                .when(playlistService).removeTrack(PLAYLIST_ID, 9);

        mockMvc.perform(delete("/api/playlists/{id}/tracks/{position}", PLAYLIST_ID, 9))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value("Track position is outside the playlist"));
    }

    private static Playlist playlist(String name) {
        return new Playlist(name);
    }
}
