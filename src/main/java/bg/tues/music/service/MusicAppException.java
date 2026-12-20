package bg.tues.music.service;

public class MusicAppException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public MusicAppException(String message) {
        super(message);
    }
}
