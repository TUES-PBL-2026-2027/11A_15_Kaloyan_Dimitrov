package bg.tues.music.service;

public class UsernameTakenException extends RuntimeException {
    public UsernameTakenException() {
        super(AuthRules.USERNAME_TAKEN_MESSAGE);
    }
}
