package bg.tues.music.repository;

import bg.tues.music.model.Playlist;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;

public interface PlaylistRepository extends JpaRepository<Playlist, Long> {
    boolean existsByUserIdAndName(long userId, String name);

    @EntityGraph(attributePaths = "tracks")
    List<Playlist> findAllByUserId(long userId);
    boolean existsByIdAndUserId(Long id, long userId);

    @EntityGraph(attributePaths = "tracks")
    Optional<Playlist> findByIdAndUserId(Long id, long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Playlist> findLockedByIdAndUserId(Long id, long userId);
}
