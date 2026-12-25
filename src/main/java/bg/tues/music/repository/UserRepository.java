package bg.tues.music.repository;

import bg.tues.music.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    boolean existsByUsername(String username);

    @Query("""
            select user.username as username, user.passwordHash as passwordHash
            from User user
            where user.username = :username
            """)
    Optional<UserCredentials> findCredentialsByUsername(@Param("username") String username);
}
