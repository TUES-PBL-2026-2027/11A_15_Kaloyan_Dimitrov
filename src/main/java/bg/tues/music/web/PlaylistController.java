package bg.tues.music.web;

import bg.tues.music.model.Playlist;
import bg.tues.music.service.PlaylistService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/playlists")
public class PlaylistController {
    private final PlaylistService playlistService;

    public PlaylistController(PlaylistService playlistService) {
        this.playlistService = playlistService;
    }

    @PostMapping
    public ResponseEntity<PlaylistResponse> createPlaylist(
            @Valid @RequestBody CreatePlaylistRequest request) {
        Playlist playlist = playlistService.createPlaylist(request.name());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(playlist.getId())
                .toUri();
        return ResponseEntity.created(location).body(PlaylistResponse.from(playlist));
    }

    @GetMapping
    public List<PlaylistResponse> listPlaylists() {
        return playlistService.listPlaylists().stream()
                .map(PlaylistResponse::from)
                .toList();
    }

    @GetMapping("/{id}")
    public PlaylistResponse getPlaylist(@PathVariable long id) {
        return PlaylistResponse.from(playlistService.getPlaylist(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePlaylist(@PathVariable long id) {
        playlistService.deletePlaylist(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/tracks")
    public PlaylistResponse addTrack(
            @PathVariable long id,
            @Valid @RequestBody AddTrackRequest request) {
        return PlaylistResponse.from(playlistService.addTrack(id, request.trackId()));
    }

    @DeleteMapping("/{id}/tracks/{position}")
    public ResponseEntity<Void> removeTrack(
            @PathVariable long id,
            @PathVariable int position) {
        playlistService.removeTrack(id, position);
        return ResponseEntity.noContent().build();
    }
}
