package bg.tues.music.service;

public class InvalidCredentialsException extends RuntimeException {
    public InvalidCredentialsException() {
        private static final long serialVersionUID = 1L;
        super(AuthRules.INVALID_CREDENTIALS_MESSAGE);
    }
}
