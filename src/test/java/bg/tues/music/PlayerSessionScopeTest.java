package bg.tues.music;

import bg.tues.music.config.PlaybackConfiguration;
import bg.tues.music.model.Track;
import bg.tues.music.model.Song;
import bg.tues.music.service.HistoryService;
import bg.tues.music.service.LibraryService;
import bg.tues.music.service.PlaylistService;
import bg.tues.music.service.PlaybackService;
import bg.tues.music.web.PlayerController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PlayerController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({PlaybackConfiguration.class, PlaybackService.class})
class PlayerSessionScopeTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LibraryService libraryService;

    @MockitoBean
    private PlaylistService playlistService;

    @MockitoBean
    private HistoryService historyService;

    @Test
    void browserSessionsHaveSeparateQueuesAndShareHistoryListener() throws Exception {
        Track firstTrack = new Song("First visitor", "Artist", 120, "first.wav");
        Track secondTrack = new Song("Second visitor", "Artist", 120, "second.wav");
        when(libraryService.getById(1L)).thenReturn(firstTrack);
        when(libraryService.getById(2L)).thenReturn(secondTrack);
        when(libraryService.listAll()).thenReturn(List.of(firstTrack, secondTrack));
        MockHttpSession firstSession = new MockHttpSession();
        MockHttpSession secondSession = new MockHttpSession();

        mockMvc.perform(post("/api/player/play-track/{trackId}", 1L).session(firstSession))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/player/play-track/{trackId}", 2L).session(secondSession))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/player").session(firstSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentTrack.title").value("First visitor"))
                .andExpect(jsonPath("$.queue[0].title").value("First visitor"));
        mockMvc.perform(get("/api/player").session(secondSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentTrack.title").value("Second visitor"))
                .andExpect(jsonPath("$.queue.length()").value(2))
                .andExpect(jsonPath("$.queue[1].title").value("Second visitor"));

        verify(historyService).onTrackStarted(firstTrack);
        verify(historyService).onTrackStarted(secondTrack);
    }
}
