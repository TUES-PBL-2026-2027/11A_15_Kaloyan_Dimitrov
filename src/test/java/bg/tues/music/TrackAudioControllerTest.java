package bg.tues.music;

import bg.tues.music.model.Song;
import bg.tues.music.model.Track;
import bg.tues.music.service.LibraryService;
import bg.tues.music.service.MediaLibrary;
import bg.tues.music.service.TrackNotFoundException;
import bg.tues.music.web.TrackAudioController;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TrackAudioController.class)
class TrackAudioControllerTest {
    private static final long TRACK_ID = 17L;
    private static final byte[] AUDIO_BYTES = {
            0, 1, 2, 3, 4, 5, 6, 7, 8, 9
    };

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LibraryService libraryService;

    @MockitoBean
    private MediaLibrary mediaLibrary;

    @TempDir
    private Path tempDirectory;

    private Track track;
    private Path audioFile;

    @BeforeEach
    void setUp() throws IOException {
        track = new Song("Test Track", "Test Artist", 120, "songs/test.wav");
        audioFile = tempDirectory.resolve("test.wav");
        Files.write(audioFile, AUDIO_BYTES);
        when(libraryService.getById(TRACK_ID)).thenReturn(track);
        when(mediaLibrary.resolve(track)).thenReturn(audioFile);
    }

    @Test
    void streamsWholeAudioFileWithWavContentType() throws Exception {
        mockMvc.perform(get("/api/tracks/{id}/audio", TRACK_ID))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.valueOf("audio/wav")))
                .andExpect(content().bytes(AUDIO_BYTES))
                .andExpect(header().string("Accept-Ranges", "bytes"));
    }

    @Test
    void streamsRequestedByteRangeAsPartialContent() throws Exception {
        mockMvc.perform(get("/api/tracks/{id}/audio", TRACK_ID)
                        .header("Range", "bytes=2-5"))
                .andExpect(status().isPartialContent())
                .andExpect(content().contentType(MediaType.valueOf("audio/wav")))
                .andExpect(content().bytes(new byte[]{2, 3, 4, 5}))
                .andExpect(header().string("Content-Range", "bytes 2-5/10"))
                .andExpect(header().string("Accept-Ranges", "bytes"));
    }

    @Test
    void unknownTrackReturnsNotFoundProblem() throws Exception {
        when(libraryService.getById(TRACK_ID)).thenThrow(new TrackNotFoundException(TRACK_ID));

        mockMvc.perform(get("/api/tracks/{id}/audio", TRACK_ID))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Track with id 17 was not found"));
    }

    @Test
    void missingAudioFileReturnsNotFoundProblemNamingTrack() throws Exception {
        when(mediaLibrary.resolve(track)).thenAnswer(invocation ->
                new MediaLibrary(tempDirectory.toString())
                        .resolve(invocation.getArgument(0)));

        mockMvc.perform(get("/api/tracks/{id}/audio", TRACK_ID))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value(
                        "Audio file for track 'Test Track' was not found: songs/test.wav"));
    }

    @Test
    void choosesContentTypeFromMp3AndOggExtensions() throws Exception {
        Path mp3File = tempDirectory.resolve("test.mp3");
        Files.write(mp3File, AUDIO_BYTES);
        when(mediaLibrary.resolve(track)).thenReturn(mp3File);
        mockMvc.perform(get("/api/tracks/{id}/audio", TRACK_ID))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.valueOf("audio/mpeg")));

        Path oggFile = tempDirectory.resolve("test.ogg");
        Files.write(oggFile, AUDIO_BYTES);
        when(mediaLibrary.resolve(track)).thenReturn(oggFile);
        mockMvc.perform(get("/api/tracks/{id}/audio", TRACK_ID))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.valueOf("audio/ogg")));
    }
}
