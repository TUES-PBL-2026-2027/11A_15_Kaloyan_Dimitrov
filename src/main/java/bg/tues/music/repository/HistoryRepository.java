package bg.tues.music.repository;

import bg.tues.music.model.HistoryEntry;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HistoryRepository extends JpaRepository<HistoryEntry, Long> {
    @EntityGraph(attributePaths = "track")
    List<HistoryEntry> findAllByUserIdOrderByPlayedAtDesc(long userId);
}
