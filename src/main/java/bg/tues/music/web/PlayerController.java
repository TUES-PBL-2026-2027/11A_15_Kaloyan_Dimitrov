package bg.tues.music.web;

import bg.tues.music.service.PlaybackService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/player")
public class PlayerController {
    private final PlaybackService playbackService;

    public PlayerController(PlaybackService playbackService) {
        this.playbackService = playbackService;
    }

    @PostMapping("/play-track/{trackId}")
    public PlayerStateResponse playTrack(@PathVariable long trackId) {
        playbackService.playTrack(trackId);
        return PlayerStateResponse.from(playbackService.getPlayer(), true);
    }

    @PostMapping("/play-playlist/{playlistId}")
    public PlayerStateResponse playPlaylist(@PathVariable long playlistId) {
        playbackService.playPlaylist(playlistId);
        return PlayerStateResponse.from(playbackService.getPlayer(), true);
    }

    @PostMapping("/next")
    public PlayerStateResponse next() {
        boolean trackStarted = playbackService.next();
        return PlayerStateResponse.from(playbackService.getPlayer(), trackStarted);
    }

    @PostMapping("/previous")
    public PlayerStateResponse previous() {
        boolean trackStarted = playbackService.previous();
        return PlayerStateResponse.from(playbackService.getPlayer(), trackStarted);
    }

    @PutMapping("/order")
    public PlayerStateResponse setOrder(@Valid @RequestBody PlayerOrderRequest request) {
        playbackService.setOrder(request.order());
        return PlayerStateResponse.from(playbackService.getPlayer(), false);
    }

    @GetMapping
    public PlayerStateResponse getPlayerState() {
        return PlayerStateResponse.from(playbackService.getPlayer(), false);
    }
}
