package bg.tues.music.service;

public class TrackAudioNotFoundException extends RuntimeException {
    public TrackAudioNotFoundException(long trackId) {
        super("Audio for track with id " + trackId + " was not found");
    }
}
