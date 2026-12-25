package bg.tues.music.config;

import bg.tues.music.service.MediaLibrary;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.core.io.ClassPathResource;

import javax.sound.sampled.AudioSystem;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DemoMediaGeneratorTest {
    @TempDir
    private Path tempDirectory;

    @Test
    void generatesShortWavFilesForEveryCatalogueAudioPath() throws Exception {
        Path mediaDirectory = tempDirectory.resolve("media");
        DemoMediaGenerator generator = new DemoMediaGenerator(
                new MediaLibrary(mediaDirectory.toString()),
                new ClassPathResource("sample-tracks.csv"));

        generator.run(new DefaultApplicationArguments(new String[0]));

        List<Path> expectedFiles = catalogueAudioPaths().stream()
                .map(mediaDirectory::resolve)
                .toList();
        assertEquals(12, expectedFiles.size());
        assertTrue(expectedFiles.stream().allMatch(Files::isRegularFile));
        try (Stream<Path> files = Files.walk(mediaDirectory)) {
            assertEquals(12, files.filter(Files::isRegularFile).count());
        }

        try (var audio = AudioSystem.getAudioInputStream(expectedFiles.get(0).toFile())) {
            assertEquals(30.0, audio.getFrameLength() / audio.getFormat().getFrameRate());
        }
    }

    @Test
    void doesNotGenerateFilesWhenMediaFolderAlreadyContainsAudio() throws Exception {
        Path mediaDirectory = tempDirectory.resolve("media");
        Files.createDirectories(mediaDirectory);
        Files.createFile(mediaDirectory.resolve("provided.mp3"));
        DemoMediaGenerator generator = new DemoMediaGenerator(
                new MediaLibrary(mediaDirectory.toString()),
                new ClassPathResource("sample-tracks.csv"));

        generator.run(new DefaultApplicationArguments(new String[0]));

        assertTrue(Files.exists(mediaDirectory.resolve("provided.mp3")));
        assertTrue(Files.notExists(mediaDirectory.resolve("songs/sample-01.wav")));
    }

    private static List<String> catalogueAudioPaths() throws IOException {
        List<String> audioPaths = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                new ClassPathResource("sample-tracks.csv").getInputStream(),
                StandardCharsets.UTF_8))) {
            String[] header = reader.readLine().split(",", -1);
            int audioPathColumn = List.of(header).indexOf("audio_path");
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.isBlank()) {
                    audioPaths.add(line.split(",", -1)[audioPathColumn]);
                }
            }
        }
        return audioPaths;
    }
}
