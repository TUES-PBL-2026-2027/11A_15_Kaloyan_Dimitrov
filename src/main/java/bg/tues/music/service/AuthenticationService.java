package bg.tues.music.service;

import bg.tues.music.model.User;
import bg.tues.music.repository.UserRepository;
import bg.tues.music.repository.UserCredentials;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthenticationService implements UserDetailsService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthenticationService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public User register(String username, String password) {
        validateUsername(username);
        validatePassword(password);
        String normalizedUsername = username.trim();
        if (userRepository.existsByUsername(normalizedUsername)) {
            throw new UsernameTakenException();
        }
        User user = new User(normalizedUsername, passwordEncoder.encode(password));
        return userRepository.save(user);
    }

    public User authenticate(String username, String password) {
        if (username == null || password == null) {
            throw new InvalidCredentialsException();
        }
        User user = userRepository.findByUsername(username.trim()).orElse(null);
        if (user == null) {
            throw new InvalidCredentialsException();
        }
        if (!user.passwordMatches(password, passwordEncoder)) {
            throw new InvalidCredentialsException();
        }
        return user;
    }

    public User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new InvalidCredentialsException();
        }
        String username = authentication.getName();
        return userRepository.findByUsername(username)
                .orElseThrow(InvalidCredentialsException::new);
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        UserCredentials credentials = userRepository.findCredentialsByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        return org.springframework.security.core.userdetails.User
                .withUsername(credentials.getUsername())
                .password(credentials.getPasswordHash())
                .authorities("ROLE_USER")
                .build();
    }

    private static void validateUsername(String username) {
        if (username == null
                || username.length() < AuthRules.MIN_USERNAME_LENGTH
                || username.length() > AuthRules.MAX_USERNAME_LENGTH
                || !username.matches(AuthRules.USERNAME_PATTERN)) {
            throw new InvalidInputException(AuthRules.USERNAME_RULE_MESSAGE);
        }
    }

    private static void validatePassword(String password) {
        if (password == null || password.length() < AuthRules.MIN_PASSWORD_LENGTH) {
            throw new InvalidInputException(AuthRules.PASSWORD_RULE_MESSAGE);
        }
    }
}
