package bg.tues.music.web;

import bg.tues.music.service.PlaybackOrder;
import bg.tues.music.service.PlaybackOrderType;
import bg.tues.music.service.Player;
import bg.tues.music.service.LibraryService;
import bg.tues.music.service.PlaylistService;
import bg.tues.music.service.RepeatOrder;
import bg.tues.music.service.SequentialOrder;
import bg.tues.music.service.ShuffleOrder;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Random;

@RestController
@RequestMapping("/api/player")
public class PlayerController {
    private final LibraryService libraryService;
    private final PlaylistService playlistService;
    private final Player player;

    public PlayerController(
            LibraryService libraryService,
            PlaylistService playlistService,
            Player player) {
        this.libraryService = libraryService;
        this.playlistService = playlistService;
        this.player = player;
    }

    @PostMapping("/play-track/{trackId}")
    public PlayerStateResponse playTrack(@PathVariable long trackId) {
        player.playQueue(libraryService.listAll(), libraryService.getById(trackId));
        return PlayerStateResponse.from(player);
    }

    @PostMapping("/play-playlist/{playlistId}")
    public PlayerStateResponse playPlaylist(@PathVariable long playlistId) {
        player.playPlaylist(playlistService.getPlaylist(playlistId));
        return PlayerStateResponse.from(player);
    }

    @PostMapping("/next")
    public PlayerStateResponse next() {
        player.next();
        return PlayerStateResponse.from(player);
    }

    @PostMapping("/previous")
    public PlayerStateResponse previous() {
        player.previous();
        return PlayerStateResponse.from(player);
    }

    @PutMapping("/order")
    public PlayerStateResponse setOrder(@Valid @RequestBody PlayerOrderRequest request) {
        player.setPlaybackOrder(createPlaybackOrder(request.order()));
        return PlayerStateResponse.from(player);
    }

    @GetMapping
    public PlayerStateResponse getPlayerState() {
        return PlayerStateResponse.from(player);
    }

    private static PlaybackOrder createPlaybackOrder(PlaybackOrderType type) {
        return switch (type) {
            case SEQUENTIAL -> new SequentialOrder();
            case SHUFFLE -> new ShuffleOrder(new Random());
            case REPEAT -> new RepeatOrder();
        };
    }
}
