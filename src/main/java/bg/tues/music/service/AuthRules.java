package bg.tues.music.service;

public final class AuthRules {
    public static final int MIN_USERNAME_LENGTH = 3;
    public static final int MAX_USERNAME_LENGTH = 30;
    public static final int MIN_PASSWORD_LENGTH = 8;
    public static final String USERNAME_PATTERN = "^[A-Za-z0-9_]+$";
    public static final String USERNAME_RULE_MESSAGE =
            "Username must be 3 to 30 letters, digits or underscores";
    public static final String PASSWORD_RULE_MESSAGE =
            "Password must be at least 8 characters";
    public static final String USERNAME_TAKEN_MESSAGE = "Username is already taken";
    public static final String INVALID_CREDENTIALS_MESSAGE = "Invalid username or password";

    private AuthRules() {
    }
}
