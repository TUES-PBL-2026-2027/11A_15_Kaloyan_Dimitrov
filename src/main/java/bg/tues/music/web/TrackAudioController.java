package bg.tues.music.web;

import bg.tues.music.service.TrackAudioService;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tracks")
public class TrackAudioController {
    private final TrackAudioService trackAudioService;

    public TrackAudioController(TrackAudioService trackAudioService) {
        this.trackAudioService = trackAudioService;
    }

    @GetMapping("/{id}/audio")
    public ResponseEntity<Resource> getAudio(@PathVariable long id) {
        Resource audio = trackAudioService.getAudio(id);
        MediaType mediaType = MediaTypeFactory.getMediaType(audio)
                .orElse(MediaType.APPLICATION_OCTET_STREAM);
        return ResponseEntity.ok()
                .header(HttpHeaders.ACCEPT_RANGES, "bytes")
                .contentType(mediaType)
                .body(audio);
    }
}
