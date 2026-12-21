package bg.tues.music.repository;

import bg.tues.music.model.Playlist;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PlaylistRepository extends JpaRepository<Playlist, Long> {
    boolean existsByName(String name);

    @Override
    @EntityGraph(attributePaths = "tracks")
    Optional<Playlist> findById(Long id);

    @Override
    @EntityGraph(attributePaths = "tracks")
    List<Playlist> findAll();
}
