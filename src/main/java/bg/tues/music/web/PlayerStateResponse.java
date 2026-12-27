package bg.tues.music.web;

import bg.tues.music.service.Player;
import bg.tues.music.service.PlaybackOrderType;

import java.util.List;

public record PlayerStateResponse(
        TrackResponse currentTrack,
        PlaybackOrderType order,
        List<TrackResponse> queue,
        boolean trackStarted) {

    public PlayerStateResponse {
        queue = List.copyOf(queue);
    }

    public static PlayerStateResponse from(Player player, boolean trackStarted) {
        TrackResponse currentTrack = player.getCurrentTrack()
                .map(TrackResponse::from)
                .orElse(null);
        List<TrackResponse> queue = player.getQueue().stream()
                .map(TrackResponse::from)
                .toList();
        return new PlayerStateResponse(currentTrack, player.getPlaybackOrderType(), queue, trackStarted);
    }
}
