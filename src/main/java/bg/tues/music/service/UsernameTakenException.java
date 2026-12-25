package bg.tues.music.service;

public class UsernameTakenException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    public UsernameTakenException() {
        super(AuthRules.USERNAME_TAKEN_MESSAGE);
    }
}
