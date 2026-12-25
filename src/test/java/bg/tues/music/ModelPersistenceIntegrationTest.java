package bg.tues.music;

import bg.tues.music.model.HistoryEntry;
import bg.tues.music.model.Playlist;
import bg.tues.music.model.Podcast;
import bg.tues.music.model.Song;
import bg.tues.music.model.Track;
import bg.tues.music.model.User;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
@Transactional
class ModelPersistenceIntegrationTest {
    @Container
    private static final PostgreSQLContainer<?> DATABASE =
            new PostgreSQLContainer<>("postgres:17-alpine")
                    .withDatabaseName("tuestune_model_test");

    @PersistenceContext
    private EntityManager entityManager;

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", DATABASE::getJdbcUrl);
        registry.add("spring.datasource.username", DATABASE::getUsername);
        registry.add("spring.datasource.password", DATABASE::getPassword);
    }

    @Test
    void persistsAndReadsSongPlaylistAndHistory() {
        User user = new User("listener", "password-hash");
        entityManager.persist(user);

        Song song = new Song("First Track", "Artist", 180, "first.mp3");
        Podcast podcast = new Podcast("Second Track", "Host", 240, "second.mp3");
        entityManager.persist(song);
        entityManager.persist(podcast);

        Playlist playlist = new Playlist(user, "Favorites");
        playlist.addTrack(song);
        playlist.addTrack(podcast);
        entityManager.persist(playlist);

        Instant playedAt = Instant.parse("2026-01-01T12:00:00Z");
        HistoryEntry historyEntry = new HistoryEntry(user, song, playedAt);
        entityManager.persist(historyEntry);
        entityManager.flush();

        Long playlistId = playlist.getId();
        Long historyId = historyEntry.getId();
        Long songId = song.getId();
        Long podcastId = podcast.getId();

        entityManager.clear();

        Playlist loadedPlaylist = entityManager.find(Playlist.class, playlistId);
        assertEquals("Favorites", loadedPlaylist.getName());
        assertEquals("listener", loadedPlaylist.getUser().getUsername());
        List<Track> loadedTracks = loadedPlaylist.getTracks();
        assertEquals(2, loadedTracks.size());
        assertInstanceOf(Song.class, loadedTracks.get(0));
        assertEquals(songId, loadedTracks.get(0).getId());
        assertInstanceOf(Podcast.class, loadedTracks.get(1));
        assertEquals(podcastId, loadedTracks.get(1).getId());

        HistoryEntry loadedHistory = entityManager.find(HistoryEntry.class, historyId);
        assertEquals(playedAt, loadedHistory.getPlayedAt());
        assertEquals(songId, loadedHistory.getTrack().getId());
        assertEquals("First Track", loadedHistory.getTrack().getTitle());
        assertEquals("listener", loadedHistory.getUser().getUsername());
    }
}
