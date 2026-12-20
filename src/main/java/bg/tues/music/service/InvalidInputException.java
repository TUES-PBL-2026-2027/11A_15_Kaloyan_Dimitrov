package bg.tues.music.service;

public class InvalidInputException extends MusicAppException {
    private static final long serialVersionUID = 1L;

    public InvalidInputException(String message) {
        super(message);
    }
}
