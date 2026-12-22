package bg.tues.music.service;

import bg.tues.music.model.Track;

public interface PlaybackListener {
    void onTrackStarted(Track track);
}
