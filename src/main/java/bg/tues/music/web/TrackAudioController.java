package bg.tues.music.web;

import bg.tues.music.service.TrackAudioService;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/tracks")
public class TrackAudioController {
    private static final Map<String, MediaType> MEDIA_TYPES_BY_EXTENSION = Map.of(
            ".wav", MediaType.valueOf("audio/wav"),
            ".mp3", MediaType.valueOf("audio/mpeg"),
            ".ogg", MediaType.valueOf("audio/ogg"));

    private final TrackAudioService trackAudioService;

    public TrackAudioController(TrackAudioService trackAudioService) {
        this.trackAudioService = trackAudioService;
    }

    @GetMapping("/{id}/audio")
    public ResponseEntity<Resource> getAudio(@PathVariable long id) {
        Resource audio = trackAudioService.getAudio(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.ACCEPT_RANGES, "bytes")
                .contentType(contentTypeFor(audio))
                .body(audio);
    }

    private static MediaType contentTypeFor(Resource audio) {
        String fileName = audio.getFilename();
        if (fileName == null) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }

        String lowerCaseFileName = fileName.toLowerCase(Locale.ROOT);
        int extensionIndex = lowerCaseFileName.lastIndexOf('.');
        if (extensionIndex < 0) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
        return MEDIA_TYPES_BY_EXTENSION.getOrDefault(
                lowerCaseFileName.substring(extensionIndex),
                MediaType.APPLICATION_OCTET_STREAM);
    }
}
