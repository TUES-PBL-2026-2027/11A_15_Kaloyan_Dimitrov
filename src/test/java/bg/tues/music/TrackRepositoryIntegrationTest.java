package bg.tues.music;

import bg.tues.music.model.Song;
import bg.tues.music.model.Track;
import bg.tues.music.repository.TrackRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DataJpaTest
@Testcontainers(disabledWithoutDocker = true)
class TrackRepositoryIntegrationTest {
    @Container
    private static final PostgreSQLContainer<?> DATABASE =
            new PostgreSQLContainer<>("postgres:17-alpine")
                    .withDatabaseName("tuestune_repository_test");

    @Autowired
    private TrackRepository trackRepository;

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", DATABASE::getJdbcUrl);
        registry.add("spring.datasource.username", DATABASE::getUsername);
        registry.add("spring.datasource.password", DATABASE::getPassword);
    }

    @Test
    void searchMatchesTitleOrCreatorIgnoringCase() {
        Track titleMatch = trackRepository.save(new Song("Blue Morning", "Another Artist", 180, "one.mp3"));
        Track creatorMatch = trackRepository.save(new Song("Other Song", "The Blue Notes", 210, "two.mp3"));
        trackRepository.save(new Song("Unrelated Song", "Different Artist", 240, "three.mp3"));
        trackRepository.flush();

        List<Track> results =
                trackRepository.findByTitleContainingIgnoreCaseOrCreatorContainingIgnoreCase("bLuE", "bLuE");

        assertEquals(2, results.size());
        assertEquals(List.of(titleMatch.getId(), creatorMatch.getId()),
                results.stream().map(Track::getId).sorted().toList());
    }
}
