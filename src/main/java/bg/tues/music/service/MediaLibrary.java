package bg.tues.music.service;

import bg.tues.music.model.Track;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Objects;

@Service
public class MediaLibrary {
    private final Path mediaDirectory;

    public MediaLibrary(@Value("${MEDIA_DIR:media}") String mediaDirectory) {
        if (mediaDirectory == null || mediaDirectory.isBlank()) {
            throw new IllegalArgumentException("Media directory must not be blank");
        }
        this.mediaDirectory = Path.of(mediaDirectory).toAbsolutePath().normalize();
    }

    public Path resolve(Track track) {
        Objects.requireNonNull(track, "Track must not be null");
        Path audioFile = resolvePath(track.getAudioPath());
        if (!Files.isRegularFile(audioFile)) {
            throw new MediaFileNotFoundException(track.getTitle(), track.getAudioPath());
        }

        try {
            return audioFile.toRealPath();
        } catch (IOException exception) {
            throw new UncheckedIOException(
                    "Could not resolve audio file for track '" + track.getTitle() + "'", exception);
        }
    }

    public Path resolvePath(String relativeAudioPath) {
        if (relativeAudioPath == null || relativeAudioPath.isBlank()) {
            throw new InvalidInputException("Audio path must not be blank");
        }

        String portablePath = relativeAudioPath.replace('\\', '/');
        if (portablePath.startsWith("/")
                || portablePath.matches("^[A-Za-z]:.*")) {
            throw new InvalidInputException("Audio path must be relative to the media directory");
        }

        Path relativePath;
        try {
            relativePath = Path.of(portablePath).normalize();
        } catch (InvalidPathException exception) {
            throw new InvalidInputException("Audio path is invalid");
        }
        if (relativePath.toString().isBlank()
                || relativePath.isAbsolute()
                || relativePath.startsWith("..")) {
            throw new InvalidInputException("Audio path must stay inside the media directory");
        }

        Path audioFile = mediaDirectory.resolve(relativePath).normalize();
        if (!audioFile.startsWith(mediaDirectory)) {
            throw new InvalidInputException("Audio path must stay inside the media directory");
        }
        verifyExistingPathStaysInsideMediaDirectory(audioFile);
        return audioFile;
    }

    public Path getMediaDirectory() {
        return mediaDirectory;
    }

    private void verifyExistingPathStaysInsideMediaDirectory(Path audioFile) {
        if (!Files.exists(mediaDirectory)) {
            return;
        }

        try {
            Path realMediaDirectory = mediaDirectory.toRealPath();
            Path existingPath = audioFile;
            while (existingPath != null && !Files.exists(existingPath)) {
                existingPath = existingPath.getParent();
            }
            if (existingPath != null && !existingPath.toRealPath().startsWith(realMediaDirectory)) {
                throw new InvalidInputException("Audio path must stay inside the media directory");
            }
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not resolve a path inside the media directory", exception);
        }
    }
}
