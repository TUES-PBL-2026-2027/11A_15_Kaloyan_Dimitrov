package bg.tues.music;

import bg.tues.music.model.Song;
import bg.tues.music.service.EmptyPlaylistException;
import bg.tues.music.service.InvalidInputException;
import bg.tues.music.service.LibraryService;
import bg.tues.music.service.PlaylistNotFoundException;
import bg.tues.music.service.TrackNotFoundException;
import bg.tues.music.web.TrackController;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Set;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TrackController.class)
@AutoConfigureMockMvc(addFilters = false)
class TrackControllerTest {
    private static final long TRACK_ID = 17L;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LibraryService libraryService;

    @Test
    void listTracksReturnsDtosInsteadOfEntities() throws Exception {
        when(libraryService.listAll())
                .thenReturn(List.of(new Song("Blue Morning", "The Artist", 180, "blue.mp3")));

        mockMvc.perform(get("/api/tracks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].type").value("SONG"))
                .andExpect(jsonPath("$[0].title").value("Blue Morning"))
                .andExpect(jsonPath("$[0].creator").value("The Artist"))
                .andExpect(jsonPath("$[0].durationSeconds").value(180))
                .andExpect(jsonPath("$[0].audioPath").doesNotExist());
    }

    @Test
    void searchQueryDelegatesToServiceAndReturnsDtos() throws Exception {
        when(libraryService.search("blue"))
                .thenReturn(List.of(new Song("Blue Morning", "The Artist", 180, "blue.mp3")));

        mockMvc.perform(get("/api/tracks").queryParam("search", "blue"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Blue Morning"));

        verify(libraryService).search("blue");
    }

    @Test
    void getTrackReturnsDto() throws Exception {
        when(libraryService.getById(TRACK_ID))
                .thenReturn(new Song("Blue Morning", "The Artist", 180, "blue.mp3"));

        mockMvc.perform(get("/api/tracks/{id}", TRACK_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("SONG"))
                .andExpect(jsonPath("$.title").value("Blue Morning"))
                .andExpect(jsonPath("$.durationSeconds").value(180));
    }

    @Test
    void invalidInputReturnsBadRequestProblemDetail() throws Exception {
        when(libraryService.search(" "))
                .thenThrow(new InvalidInputException("Search text must not be blank"));

        mockMvc.perform(get("/api/tracks").queryParam("search", " "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value("Search text must not be blank"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void beanValidationFailureReturnsBadRequestProblemDetail() throws Exception {
        ConstraintViolation<?> violation = mock(ConstraintViolation.class);
        when(violation.getMessage()).thenReturn("Search text must not be blank");
        doThrow(new ConstraintViolationException("Validation failed", Set.of(violation)))
                .when(libraryService).search("invalid");

        mockMvc.perform(get("/api/tracks").queryParam("search", "invalid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value("Search text must not be blank"));
    }

    @Test
    void missingTrackReturnsNotFoundProblemDetail() throws Exception {
        when(libraryService.getById(TRACK_ID)).thenThrow(new TrackNotFoundException(TRACK_ID));

        mockMvc.perform(get("/api/tracks/{id}", TRACK_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Track with id 17 was not found"));
    }

    @Test
    void missingPlaylistReturnsNotFoundProblemDetail() throws Exception {
        when(libraryService.getById(TRACK_ID)).thenThrow(new PlaylistNotFoundException(TRACK_ID));

        mockMvc.perform(get("/api/tracks/{id}", TRACK_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Playlist with id 17 was not found"));
    }

    @Test
    void emptyPlaylistReturnsConflictProblemDetail() throws Exception {
        when(libraryService.listAll()).thenThrow(new EmptyPlaylistException());

        mockMvc.perform(get("/api/tracks"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value("The playlist has no tracks"));
    }

}
