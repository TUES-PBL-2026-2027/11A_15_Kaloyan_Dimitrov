package bg.tues.music.config;

import bg.tues.music.model.User;
import bg.tues.music.repository.UserRepository;
import bg.tues.music.service.CurrentUser;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class SecurityCurrentUser implements CurrentUser {
    private final UserRepository userRepository;

    public SecurityCurrentUser(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public long getId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new IllegalStateException("No authenticated user");
        }
        User user = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("Authenticated user not found"));
        return user.getId();
    }
}
