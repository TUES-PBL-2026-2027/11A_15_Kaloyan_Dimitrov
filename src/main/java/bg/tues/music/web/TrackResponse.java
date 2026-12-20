package bg.tues.music.web;

import bg.tues.music.model.Podcast;
import bg.tues.music.model.Song;
import bg.tues.music.model.Track;

public record TrackResponse(
        Long id,
        String type,
        String title,
        String creator,
        int durationSeconds) {

    public static TrackResponse from(Track track) {
        String type = switch (track) {
            case Song ignored -> "SONG";
            case Podcast ignored -> "PODCAST";
            default -> throw new IllegalArgumentException("Unsupported track type");
        };
        return new TrackResponse(
                track.getId(),
                type,
                track.getTitle(),
                track.getCreator(),
                track.getDurationSeconds());
    }
}
