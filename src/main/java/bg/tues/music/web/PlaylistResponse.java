package bg.tues.music.web;

import bg.tues.music.model.Playlist;

import java.util.List;

public record PlaylistResponse(Long id, String name, List<TrackResponse> tracks) {
    public PlaylistResponse {
        tracks = List.copyOf(tracks);
    }

    public static PlaylistResponse from(Playlist playlist) {
        return new PlaylistResponse(
                playlist.getId(),
                playlist.getName(),
                playlist.getTracks().stream()
                        .map(TrackResponse::from)
                        .toList());
    }
}
