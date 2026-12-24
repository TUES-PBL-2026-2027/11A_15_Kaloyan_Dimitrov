package bg.tues.music.service;

import bg.tues.music.model.Track;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;

@Service
public class TrackAudioService {
    private final LibraryService libraryService;
    private final Path mediaDirectory;

    public TrackAudioService(
            LibraryService libraryService,
            @Value("${tuestune.media-directory:}") String mediaDirectory) {
        this.libraryService = libraryService;
        this.mediaDirectory = mediaDirectory == null || mediaDirectory.isBlank()
                ? null
                : Path.of(mediaDirectory).toAbsolutePath().normalize();
    }

    public Resource getAudio(long trackId) {
        Track track = libraryService.getById(trackId);
        Path relativePath;
        try {
            relativePath = Path.of(track.getAudioPath()).normalize();
        } catch (InvalidPathException exception) {
            throw audioNotFound(track);
        }

        if (relativePath.isAbsolute() || relativePath.startsWith("..")) {
            throw audioNotFound(track);
        }

        if (mediaDirectory == null) {
            String classpathLocation = "media/" + relativePath.toString().replace('\\', '/');
            Resource resource = new ClassPathResource(classpathLocation);
            if (!resource.exists() || !resource.isReadable()) {
                throw audioNotFound(track);
            }
            return resource;
        }

        Path audioFile = mediaDirectory.resolve(relativePath).normalize();
        if (!audioFile.startsWith(mediaDirectory) || !Files.isRegularFile(audioFile) || !Files.isReadable(audioFile)) {
            throw audioNotFound(track);
        }

        try {
            Path realMediaDirectory = mediaDirectory.toRealPath();
            Path realAudioFile = audioFile.toRealPath();
            if (!realAudioFile.startsWith(realMediaDirectory)) {
                throw audioNotFound(track);
            }
            return new FileSystemResource(realAudioFile);
        } catch (IOException exception) {
            throw audioNotFound(track);
        }
    }

    private static TrackAudioNotFoundException audioNotFound(Track track) {
        return new TrackAudioNotFoundException(track.getTitle(), track.getAudioPath());
    }
}
