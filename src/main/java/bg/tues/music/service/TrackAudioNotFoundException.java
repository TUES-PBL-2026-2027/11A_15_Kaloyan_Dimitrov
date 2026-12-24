package bg.tues.music.service;

public class TrackAudioNotFoundException extends RuntimeException {
    public TrackAudioNotFoundException(String trackTitle, String audioPath) {
        super("Audio file for track '" + trackTitle + "' was not found: " + audioPath);
    }
}
