package bg.tues.music.repository;

import bg.tues.music.model.HistoryEntry;
import bg.tues.music.model.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HistoryRepository extends JpaRepository<HistoryEntry, Long> {
    @EntityGraph(attributePaths = "track")
    List<HistoryEntry> findAllByOrderByPlayedAtDesc();
    List<HistoryEntry> findAllByUserOrderByPlayedAtDesc(User user);
    @EntityGraph(attributePaths = "track")
    List<HistoryEntry> findAllByUserIdOrderByPlayedAtDesc(long userId);
}
