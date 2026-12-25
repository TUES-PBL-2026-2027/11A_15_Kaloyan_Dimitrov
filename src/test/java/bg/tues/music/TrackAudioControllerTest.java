package bg.tues.music;

import bg.tues.music.service.MediaFileNotFoundException;
import bg.tues.music.service.TrackAudioNotFoundException;
import bg.tues.music.service.TrackAudioService;
import bg.tues.music.service.TrackNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(bg.tues.music.web.TrackAudioController.class)
@AutoConfigureMockMvc(addFilters = false)
class TrackAudioControllerTest {
    @TempDir
    private Path tempDirectory;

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
                .andExpect(content().contentType(MediaType.valueOf("audio/wav")))
                .andExpect(header().string(HttpHeaders.ACCEPT_RANGES, "bytes"))
                .andExpect(content().bytes(audioBytes));

        mockMvc.perform(get("/api/tracks/1/audio").header(HttpHeaders.RANGE, "bytes=0-43"))
                .andExpect(status().isPartialContent())
                .andExpect(content().contentType(MediaType.valueOf("audio/wav")))
                .andExpect(header().string(HttpHeaders.CONTENT_RANGE, "bytes 0-43/" + audioBytes.length))
                .andExpect(header().string(HttpHeaders.ACCEPT_RANGES, "bytes"))
                .andExpect(result -> assertTrue(Arrays.equals(
                        Arrays.copyOfRange(audioBytes, 0, 44),
                        result.getResponse().getContentAsByteArray())));
    }

    @Test
    void unknownTrackReturnsNotFoundProblemDetail() throws Exception {
        when(trackAudioService.getAudio(1L)).thenThrow(new TrackNotFoundException(1L));

        mockMvc.perform(get("/api/tracks/1/audio"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Track with id 1 was not found"));
    }

    @Test
    void missingAudioReturnsNotFoundProblemDetail() throws Exception {
        when(trackAudioService.getAudio(1L)).thenThrow(
                new TrackAudioNotFoundException("Paper Satellites", "songs/sample-01.wav"));

        mockMvc.perform(get("/api/tracks/1/audio"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value(
                        "Audio file for track 'Paper Satellites' was not found: songs/sample-01.wav"));
    }

    @Test
    void mediaLibraryMissingAudioReturnsNotFoundProblemDetail() throws Exception {
        when(trackAudioService.getAudio(1L)).thenThrow(
                new MediaFileNotFoundException("Paper Satellites", "songs/sample-01.wav"));

        mockMvc.perform(get("/api/tracks/1/audio"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value(
                        "Audio file for track 'Paper Satellites' was not found: songs/sample-01.wav"));
    }

    @Test
    void servesMp3AndOggWithTheirMediaTypes() throws Exception {
        byte[] audioBytes = {1, 2, 3};
        Path mp3File = tempDirectory.resolve("sample.mp3");
        Files.write(mp3File, audioBytes);
        when(trackAudioService.getAudio(1L)).thenReturn(new FileSystemResource(mp3File));

        mockMvc.perform(get("/api/tracks/1/audio"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.valueOf("audio/mpeg")));

        Path oggFile = tempDirectory.resolve("sample.ogg");
        Files.write(oggFile, audioBytes);
        when(trackAudioService.getAudio(1L)).thenReturn(new FileSystemResource(oggFile));

        mockMvc.perform(get("/api/tracks/1/audio"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.valueOf("audio/ogg")));
    }
}
