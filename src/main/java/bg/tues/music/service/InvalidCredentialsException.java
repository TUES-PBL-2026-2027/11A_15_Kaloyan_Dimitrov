package bg.tues.music.service;

public class InvalidCredentialsException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    public InvalidCredentialsException() {
        super(AuthRules.INVALID_CREDENTIALS_MESSAGE);
    }
}
