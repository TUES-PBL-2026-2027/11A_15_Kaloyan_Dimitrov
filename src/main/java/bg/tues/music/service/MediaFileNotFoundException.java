package bg.tues.music.service;

public class MediaFileNotFoundException extends MusicAppException {
    private static final long serialVersionUID = 1L;

    public MediaFileNotFoundException(String trackTitle, String audioPath) {
        super("Audio file for track '" + trackTitle + "' was not found: " + audioPath);
    }
}
