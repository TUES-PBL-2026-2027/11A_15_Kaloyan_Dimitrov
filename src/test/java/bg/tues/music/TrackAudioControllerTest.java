package bg.tues.music;

import bg.tues.music.service.TrackAudioNotFoundException;
import bg.tues.music.service.TrackAudioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(bg.tues.music.web.TrackAudioController.class)
class TrackAudioControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TrackAudioService trackAudioService;

    @Test
    void servesBundledAudioWithByteRangesForSeeking() throws Exception {
        ClassPathResource audio = new ClassPathResource("media/songs/sample-01.wav");
        byte[] audioBytes = audio.getInputStream().readAllBytes();
        when(trackAudioService.getAudio(1L)).thenReturn(audio);

        mockMvc.perform(get("/api/tracks/1/audio"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.parseMediaType("audio/x-wav")))
                .andExpect(header().string(HttpHeaders.ACCEPT_RANGES, "bytes"))
                .andExpect(content().bytes(audioBytes));

        mockMvc.perform(get("/api/tracks/1/audio").header(HttpHeaders.RANGE, "bytes=0-43"))
                .andExpect(status().isPartialContent())
                .andExpect(header().string(HttpHeaders.CONTENT_RANGE, "bytes 0-43/" + audioBytes.length))
                .andExpect(result -> assertTrue(Arrays.equals(
                        Arrays.copyOfRange(audioBytes, 0, 44),
                        result.getResponse().getContentAsByteArray())));
    }

    @Test
    void missingAudioReturnsNotFoundProblemDetail() throws Exception {
        when(trackAudioService.getAudio(1L)).thenThrow(new TrackAudioNotFoundException(1L));

        mockMvc.perform(get("/api/tracks/1/audio"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Audio for track with id 1 was not found"));
    }
}
