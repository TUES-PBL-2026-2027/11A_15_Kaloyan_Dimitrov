package bg.tues.music.web;

import bg.tues.music.model.User;

import java.time.Instant;

public record AuthResponse(Long id, String username, Instant createdAt) {
    public static AuthResponse from(User user) {
        return new AuthResponse(user.getId(), user.getUsername(), user.getCreatedAt());
    }
}
