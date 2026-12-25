package bg.tues.music;

import bg.tues.music.config.DemoMediaGenerator;
import bg.tues.music.model.Song;
import bg.tues.music.service.LibraryService;
import bg.tues.music.service.MediaLibrary;
import bg.tues.music.service.TrackAudioNotFoundException;
import bg.tues.music.service.TrackAudioService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrackAudioServiceTest {
    @Mock
    private LibraryService libraryService;

    @TempDir
    private Path mediaDirectory;

    @Test
    void resolvesGeneratedDemoAudioFromMediaDirectory() throws Exception {
        when(libraryService.getById(1L))
                .thenReturn(new Song("Demo", "Creator", 30, "songs/sample-01.wav"));
        DemoMediaGenerator generator = new DemoMediaGenerator(
                new MediaLibrary(mediaDirectory.toString()),
                new ClassPathResource("sample-tracks.csv"));
        generator.run(new DefaultApplicationArguments(new String[0]));

        Resource audio = new TrackAudioService(libraryService, mediaDirectory.toString()).getAudio(1L);

        assertTrue(audio.exists());
        assertTrue(audio.contentLength() > 44);
    }

    @Test
    void resolvesAudioWithinConfiguredMediaDirectory() throws Exception {
        Path audioFile = mediaDirectory.resolve("songs/sample.wav");
        Files.createDirectories(audioFile.getParent());
        byte[] contents = {1, 2, 3};
        Files.write(audioFile, contents);
        when(libraryService.getById(1L))
                .thenReturn(new Song("Demo", "Creator", 30, "songs/sample.wav"));

        Resource audio = new TrackAudioService(libraryService, mediaDirectory.toString()).getAudio(1L);

        assertArrayEquals(contents, audio.getInputStream().readAllBytes());
    }

    @Test
    void rejectsAudioPathsOutsideConfiguredMediaDirectory() {
        when(libraryService.getById(1L))
                .thenReturn(new Song("Demo", "Creator", 30, "../outside.wav"));

        assertThrows(TrackAudioNotFoundException.class,
                () -> new TrackAudioService(libraryService, mediaDirectory.toString()).getAudio(1L));
    }

    @Test
    void reportsMissingAudioFiles() {
        when(libraryService.getById(1L))
                .thenReturn(new Song("Demo", "Creator", 30, "songs/missing.wav"));

        assertThrows(TrackAudioNotFoundException.class,
                () -> new TrackAudioService(libraryService, mediaDirectory.toString()).getAudio(1L));
    }
}
