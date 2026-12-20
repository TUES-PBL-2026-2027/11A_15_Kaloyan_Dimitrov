package bg.tues.music;

import bg.tues.music.model.Song;
import bg.tues.music.model.Track;
import bg.tues.music.repository.TrackRepository;
import bg.tues.music.service.InvalidInputException;
import bg.tues.music.service.LibraryService;
import bg.tues.music.service.TrackNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LibraryServiceTest {
    private static final long TRACK_ID = 17L;

    @Mock
    private TrackRepository trackRepository;

    private LibraryService libraryService;

    @BeforeEach
    void setUp() {
        libraryService = new LibraryService(trackRepository);
    }

    @Test
    void searchReturnsTitleMatches() {
        Track track = song("Blue Morning", "Other Artist");
        when(trackRepository.findByTitleContainingIgnoreCaseOrCreatorContainingIgnoreCase("Blue", "Blue"))
                .thenReturn(List.of(track));

        assertEquals(List.of(track), libraryService.search("Blue"));
    }

    @Test
    void searchReturnsCreatorMatches() {
        Track track = song("Other Title", "Blue Artist");
        when(trackRepository.findByTitleContainingIgnoreCaseOrCreatorContainingIgnoreCase("Blue", "Blue"))
                .thenReturn(List.of(track));

        assertEquals(List.of(track), libraryService.search("Blue"));
    }

    @Test
    void searchReturnsEmptyListWhenNoTrackMatches() {
        when(trackRepository.findByTitleContainingIgnoreCaseOrCreatorContainingIgnoreCase("Missing", "Missing"))
                .thenReturn(List.of());

        assertEquals(List.of(), libraryService.search("Missing"));
    }

    @Test
    void searchTrimsTextBeforeCallingRepository() {
        when(trackRepository.findByTitleContainingIgnoreCaseOrCreatorContainingIgnoreCase("Blue", "Blue"))
                .thenReturn(List.of());

        libraryService.search("  Blue  ");

        verify(trackRepository)
                .findByTitleContainingIgnoreCaseOrCreatorContainingIgnoreCase("Blue", "Blue");
    }

    @Test
    void searchMatchesMixedCaseQueryByPassingItToCaseInsensitiveRepositoryMethod() {
        Track track = song("Blue Morning", "Other Artist");
        when(trackRepository.findByTitleContainingIgnoreCaseOrCreatorContainingIgnoreCase("bLuE", "bLuE"))
                .thenReturn(List.of(track));

        assertEquals(List.of(track), libraryService.search("bLuE"));
    }

    @Test
    void searchRejectsNullOrBlankText() {
        InvalidInputException nullText = assertThrows(
                InvalidInputException.class,
                () -> libraryService.search(null));
        InvalidInputException blankText = assertThrows(
                InvalidInputException.class,
                () -> libraryService.search(" \t "));

        assertEquals("Search text must not be blank", nullText.getMessage());
        assertEquals("Search text must not be blank", blankText.getMessage());
        verifyNoInteractions(trackRepository);
    }

    @Test
    void getByIdThrowsWhenTrackDoesNotExist() {
        when(trackRepository.findById(TRACK_ID)).thenReturn(Optional.empty());

        TrackNotFoundException exception = assertThrows(
                TrackNotFoundException.class,
                () -> libraryService.getById(TRACK_ID));

        assertEquals("Track with id 17 was not found", exception.getMessage());
    }

    private static Track song(String title, String creator) {
        return new Song(title, creator, 120, "track.mp3");
    }
}
