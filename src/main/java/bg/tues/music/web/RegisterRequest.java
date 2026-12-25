package bg.tues.music.web;

import bg.tues.music.service.AuthRules;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @Size(min = AuthRules.MIN_USERNAME_LENGTH, max = AuthRules.MAX_USERNAME_LENGTH,
                message = AuthRules.USERNAME_RULE_MESSAGE)
        @Pattern(regexp = AuthRules.USERNAME_PATTERN, message = AuthRules.USERNAME_RULE_MESSAGE)
        String username,

        @Size(min = AuthRules.MIN_PASSWORD_LENGTH, message = AuthRules.PASSWORD_RULE_MESSAGE)
        String password) {
}
