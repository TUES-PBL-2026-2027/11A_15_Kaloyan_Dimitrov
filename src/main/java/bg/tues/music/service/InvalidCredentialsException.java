package bg.tues.music.service;

public class InvalidCredentialsException extends RuntimeException {
    public InvalidCredentialsException() {
        super(AuthRules.INVALID_CREDENTIALS_MESSAGE);
    }
}
