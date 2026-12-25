package bg.tues.music.repository;

import bg.tues.music.model.Playlist;
import bg.tues.music.model.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PlaylistRepository extends JpaRepository<Playlist, Long> {
    boolean existsByName(String name);
    boolean existsByUserAndName(User user, String name);
    boolean existsByUserIdAndName(long userId, String name);

    List<Playlist> findAllByUser(User user);
    @EntityGraph(attributePaths = "tracks")
    List<Playlist> findAllByUserId(long userId);
    boolean existsByIdAndUser(Long id, User user);
    boolean existsByIdAndUserId(Long id, long userId);

    @Override
    @EntityGraph(attributePaths = "tracks")
    Optional<Playlist> findById(Long id);

    @EntityGraph(attributePaths = "tracks")
    Optional<Playlist> findByIdAndUser(Long id, User user);

    @EntityGraph(attributePaths = "tracks")
    Optional<Playlist> findByIdAndUserId(Long id, long userId);

    @Override
    @EntityGraph(attributePaths = "tracks")
    List<Playlist> findAll();
}
