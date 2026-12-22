package bg.tues.music.service;

import bg.tues.music.model.Track;

import java.util.List;
import java.util.Optional;

public interface PlaybackOrder {
    Optional<Integer> next(List<Track> tracks, int currentPosition);

    Optional<Integer> previous(List<Track> tracks, int currentPosition);

    PlaybackOrderType type();
}
