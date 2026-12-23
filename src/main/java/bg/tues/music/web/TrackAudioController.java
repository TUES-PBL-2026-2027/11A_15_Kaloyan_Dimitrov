package bg.tues.music.web;

import bg.tues.music.service.LibraryService;
import bg.tues.music.service.MediaLibrary;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/tracks")
public class TrackAudioController {
    private static final Map<String, MediaType> MEDIA_TYPES_BY_EXTENSION = Map.of(
            ".wav", MediaType.valueOf("audio/wav"),
            ".mp3", MediaType.valueOf("audio/mpeg"),
            ".ogg", MediaType.valueOf("audio/ogg"));

    private final LibraryService libraryService;
    private final MediaLibrary mediaLibrary;

    public TrackAudioController(LibraryService libraryService, MediaLibrary mediaLibrary) {
        this.libraryService = libraryService;
        this.mediaLibrary = mediaLibrary;
    }

    @GetMapping("/{id}/audio")
    public ResponseEntity<Resource> streamTrackAudio(@PathVariable long id) {
        Path audioFile = mediaLibrary.resolve(libraryService.getById(id));
        Resource resource = new FileSystemResource(audioFile);
        MediaType contentType = contentTypeFor(audioFile);

        return ResponseEntity.ok()
                .header(HttpHeaders.ACCEPT_RANGES, "bytes")
                .contentType(contentType)
                .body(resource);
    }

    private static MediaType contentTypeFor(Path audioFile) {
        String fileName = audioFile.getFileName().toString().toLowerCase(Locale.ROOT);
        int extensionIndex = fileName.lastIndexOf('.');
        if (extensionIndex < 0) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
        return MEDIA_TYPES_BY_EXTENSION.getOrDefault(
                fileName.substring(extensionIndex),
                MediaType.APPLICATION_OCTET_STREAM);
    }
}
