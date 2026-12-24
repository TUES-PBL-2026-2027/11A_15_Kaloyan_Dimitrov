package bg.tues.music;

import bg.tues.music.model.Song;
import bg.tues.music.service.InvalidInputException;
import bg.tues.music.service.MediaFileNotFoundException;
import bg.tues.music.service.MediaLibrary;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MediaLibraryTest {
    @TempDir
    private Path tempDirectory;

    @Test
    void resolvesExistingTrackAudioInsideMediaFolder() throws IOException {
        Path mediaDirectory = mediaDirectory();
        Path audioFile = mediaDirectory.resolve("songs/sample.wav");
        Files.createDirectories(audioFile.getParent());
        Files.createFile(audioFile);
        MediaLibrary mediaLibrary = new MediaLibrary(mediaDirectory.toString());

        assertEquals(audioFile.toRealPath(), mediaLibrary.resolve(
                new Song("Sample Track", "Artist", 120, "songs/sample.wav")));
    }

    @Test
    void rejectsPathTraversalAndAbsolutePaths() {
        MediaLibrary mediaLibrary = new MediaLibrary(mediaDirectory().toString());

        assertThrows(InvalidInputException.class, () -> mediaLibrary.resolvePath("../outside.wav"));
        assertThrows(InvalidInputException.class, () -> mediaLibrary.resolvePath("songs/../../outside.wav"));
        assertThrows(InvalidInputException.class, () -> mediaLibrary.resolvePath("C:/outside.wav"));
    }

    @Test
    void missingMediaErrorNamesTheTrack() {
        MediaLibrary mediaLibrary = new MediaLibrary(mediaDirectory().toString());

        MediaFileNotFoundException exception = assertThrows(
                MediaFileNotFoundException.class,
                () -> mediaLibrary.resolve(new Song(
                        "Paper Satellites", "Mira Solis", 214, "songs/sample-01.wav")));

        assertTrue(exception.getMessage().contains("Paper Satellites"));
        assertTrue(exception.getMessage().contains("songs/sample-01.wav"));
    }

    @Test
    void rejectsExistingSymlinkThatEscapesMediaDirectory() throws IOException {
        Path mediaDirectory = mediaDirectory();
        Path outsideFile = tempDirectory.resolve("outside-audio.wav");
        Files.createFile(outsideFile);
        Path link = mediaDirectory.resolve("escape.wav");
        Files.createDirectories(mediaDirectory);
        try {
            Files.createSymbolicLink(link, outsideFile);
        } catch (UnsupportedOperationException | IOException | SecurityException exception) {
            Files.deleteIfExists(outsideFile);
            return;
        }

        MediaLibrary mediaLibrary = new MediaLibrary(mediaDirectory.toString());
        assertThrows(InvalidInputException.class, () -> mediaLibrary.resolvePath("escape.wav"));
    }

    private Path mediaDirectory() {
        return tempDirectory.resolve("media");
    }
}
