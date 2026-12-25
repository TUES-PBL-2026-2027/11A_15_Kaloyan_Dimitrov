package bg.tues.music;

import bg.tues.music.model.Song;
import bg.tues.music.model.Track;
import bg.tues.music.model.User;
import bg.tues.music.repository.TrackRepository;
import bg.tues.music.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@Testcontainers(disabledWithoutDocker = true)
class PlaylistApiIntegrationTest {
    @Container
    private static final PostgreSQLContainer<?> DATABASE =
            new PostgreSQLContainer<>("postgres:17-alpine")
                    .withDatabaseName("tuestune_playlist_api_test");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TrackRepository trackRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", DATABASE::getJdbcUrl);
        registry.add("spring.datasource.username", DATABASE::getUsername);
        registry.add("spring.datasource.password", DATABASE::getPassword);
    }

    @Test
    @WithMockUser(username = "playlist_test_user")
    void managesPlaylistThroughApiAndRetainsTracksAfterPlaylistDeletion() throws Exception {
        userRepository.save(new User(
                "playlist_test_user",
                passwordEncoder.encode("playlist-test-password")));
        List<Track> tracks = trackRepository.saveAll(List.of(
                new Song("Flow Track One", "Flow Artist", 180, "flow/one.wav"),
                new Song("Flow Track Two", "Flow Artist", 190, "flow/two.wav")));
        trackRepository.flush();
        long firstTrackId = tracks.get(0).getId();
        long secondTrackId = tracks.get(1).getId();

        String createResponse = mockMvc.perform(post("/api/playlists")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"API Flow Playlist"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        JsonNode createdPlaylist = objectMapper.readTree(createResponse);
        long playlistId = createdPlaylist.get("id").asLong();

        addTrack(playlistId, firstTrackId);
        addTrack(playlistId, secondTrackId);
        addTrack(playlistId, firstTrackId);

        mockMvc.perform(get("/api/playlists/{id}", playlistId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tracks.length()").value(3))
                .andExpect(jsonPath("$.tracks[0].id").value(firstTrackId))
                .andExpect(jsonPath("$.tracks[1].id").value(secondTrackId))
                .andExpect(jsonPath("$.tracks[2].id").value(firstTrackId));

        mockMvc.perform(delete("/api/playlists/{id}/tracks/{position}", playlistId, 1))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/playlists/{id}", playlistId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tracks.length()").value(2))
                .andExpect(jsonPath("$.tracks[0].id").value(firstTrackId))
                .andExpect(jsonPath("$.tracks[1].id").value(firstTrackId));

        mockMvc.perform(delete("/api/playlists/{id}", playlistId))
                .andExpect(status().isNoContent());

        assertEquals(2, trackRepository.findAllById(List.of(firstTrackId, secondTrackId)).size());
    }

    private void addTrack(long playlistId, long trackId) throws Exception {
        mockMvc.perform(post("/api/playlists/{id}/tracks", playlistId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"trackId\":%d}".formatted(trackId)))
                .andExpect(status().isOk());
    }
}
