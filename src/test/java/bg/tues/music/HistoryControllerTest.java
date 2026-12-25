package bg.tues.music;

import bg.tues.music.model.HistoryEntry;
import bg.tues.music.model.Song;
import bg.tues.music.service.HistoryService;
import bg.tues.music.web.HistoryController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(HistoryController.class)
@AutoConfigureMockMvc(addFilters = false)
class HistoryControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private HistoryService historyService;

    @Test
    void listHistoryReturnsHistoryDtosInServiceOrder() throws Exception {
        HistoryEntry newest = new HistoryEntry(
                new Song("Newest", "Artist", 120, "newest.wav"),
                Instant.parse("2026-12-22T18:00:00Z"));
        HistoryEntry older = new HistoryEntry(
                new Song("Older", "Artist", 120, "older.wav"),
                Instant.parse("2026-12-22T17:00:00Z"));
        when(historyService.listHistory()).thenReturn(List.of(newest, older));

        mockMvc.perform(get("/api/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].track.title").value("Newest"))
                .andExpect(jsonPath("$[0].playedAt").value("2026-12-22T18:00:00Z"))
                .andExpect(jsonPath("$[1].track.title").value("Older"))
                .andExpect(jsonPath("$[0].track.audioPath").doesNotExist());
    }
}
