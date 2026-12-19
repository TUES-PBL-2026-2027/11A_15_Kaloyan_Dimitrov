package bg.tues.music;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Testcontainers(disabledWithoutDocker = true)
class SchemaMigrationTest {
    @Container
    private static final PostgreSQLContainer<?> DATABASE =
            new PostgreSQLContainer<>("postgres:17-alpine")
                    .withDatabaseName("tuestune_test");

    @BeforeAll
    static void applyMigration() {
        Flyway.configure()
                .dataSource(DATABASE.getJdbcUrl(), DATABASE.getUsername(), DATABASE.getPassword())
                .load()
                .migrate();
    }

    @Test
    void migrationCreatesTablesAndAllowsSameTrackAtMultiplePositions() throws SQLException {
        try (Connection connection = openConnection()) {
            long trackId = insertTrack(connection, "SONG", "A Song", "An Artist", 180, "song.mp3");
            long playlistId = insertPlaylist(connection, "Favorites");

            insertPlaylistTrack(connection, playlistId, trackId, 0);
            insertPlaylistTrack(connection, playlistId, trackId, 1);

            assertEquals(2, countRows(connection,
                    "SELECT count(*) FROM playlist_tracks WHERE playlist_id = " + playlistId));
        }
    }

    @Test
    void trackAndPlaylistChecksRejectInvalidValues() throws SQLException {
        assertSqlFails("INSERT INTO tracks (type, title, creator, duration_seconds, audio_path) "
                + "VALUES ('ALBUM', 'Title', 'Creator', 1, 'audio.mp3')");
        assertSqlFails("INSERT INTO tracks (type, title, creator, duration_seconds, audio_path) "
                + "VALUES ('SONG', '  ', 'Creator', 1, 'audio.mp3')");
        assertSqlFails("INSERT INTO tracks (type, title, creator, duration_seconds, audio_path) "
                + "VALUES ('SONG', 'Title', '  ', 1, 'audio.mp3')");
        assertSqlFails("INSERT INTO tracks (type, title, creator, duration_seconds, audio_path) "
                + "VALUES ('SONG', 'Title', 'Creator', 0, 'audio.mp3')");
        assertSqlFails("INSERT INTO tracks (type, title, creator, duration_seconds, audio_path) "
                + "VALUES ('PODCAST', 'Title', 'Creator', 1, E'\\t\\n')");
        assertSqlFails("INSERT INTO playlists (name) VALUES ('  ')");
    }

    @Test
    void playlistNameMustBeUnique() throws SQLException {
        try (Connection connection = openConnection()) {
            insertPlaylist(connection, "Unique name");
        }

        assertSqlFails("INSERT INTO playlists (name) VALUES ('Unique name')");
    }

    @Test
    void deletingPlaylistCascadesToPlaylistTracks() throws SQLException {
        long playlistId;
        try (Connection connection = openConnection()) {
            long trackId = insertTrack(connection, "PODCAST", "An Episode", "A Host", 120, "episode.mp3");
            playlistId = insertPlaylist(connection, "To delete");
            insertPlaylistTrack(connection, playlistId, trackId, 0);
        }

        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "DELETE FROM playlists WHERE id = ?")) {
            statement.setLong(1, playlistId);
            statement.executeUpdate();
        }

        try (Connection connection = openConnection()) {
            assertEquals(0, countRows(connection,
                    "SELECT count(*) FROM playlist_tracks WHERE playlist_id = " + playlistId));
        }
    }

    @Test
    void trackDeletionIsRestrictedWhileReferencedByPlaylistOrHistory() throws SQLException {
        long playlistTrackId;
        long historyTrackId;
        try (Connection connection = openConnection()) {
            playlistTrackId = insertTrack(connection, "SONG", "Playlist song", "Artist", 90, "one.mp3");
            long playlistId = insertPlaylist(connection, "Protected playlist");
            insertPlaylistTrack(connection, playlistId, playlistTrackId, 0);

            historyTrackId = insertTrack(connection, "PODCAST", "History episode", "Host", 60, "two.mp3");
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO history (track_id, played_at) VALUES (?, CURRENT_TIMESTAMP)")) {
                statement.setLong(1, historyTrackId);
                statement.executeUpdate();
            }
        }

        assertSqlFails("DELETE FROM tracks WHERE id = " + playlistTrackId);
        assertSqlFails("DELETE FROM tracks WHERE id = " + historyTrackId);
    }

    @Test
    void negativePlaylistPositionIsRejected() throws SQLException {
        long trackId;
        long playlistId;
        try (Connection connection = openConnection()) {
            trackId = insertTrack(connection, "SONG", "Position song", "Artist", 90, "position.mp3");
            playlistId = insertPlaylist(connection, "Position playlist");
        }

        assertSqlFails("INSERT INTO playlist_tracks (playlist_id, track_id, position) VALUES ("
                + playlistId + ", " + trackId + ", -1)");
    }

    private static Connection openConnection() throws SQLException {
        return DriverManager.getConnection(
                DATABASE.getJdbcUrl(),
                DATABASE.getUsername(),
                DATABASE.getPassword());
    }

    private static long insertTrack(
            Connection connection,
            String type,
            String title,
            String creator,
            int durationSeconds,
            String audioPath) throws SQLException {
        String sql = "INSERT INTO tracks (type, title, creator, duration_seconds, audio_path) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, type);
            statement.setString(2, title);
            statement.setString(3, creator);
            statement.setInt(4, durationSeconds);
            statement.setString(5, audioPath);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Track insert did not return a generated id");
                }
                return keys.getLong(1);
            }
        }
    }

    private static long insertPlaylist(Connection connection, String name) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO playlists (name) VALUES (?)",
                Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, name);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Playlist insert did not return a generated id");
                }
                return keys.getLong(1);
            }
        }
    }

    private static void insertPlaylistTrack(
            Connection connection,
            long playlistId,
            long trackId,
            int position) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO playlist_tracks (playlist_id, track_id, position) VALUES (?, ?, ?)")) {
            statement.setLong(1, playlistId);
            statement.setLong(2, trackId);
            statement.setInt(3, position);
            statement.executeUpdate();
        }
    }

    private static int countRows(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            resultSet.next();
            return resultSet.getInt(1);
        }
    }

    private static void assertSqlFails(String sql) {
        assertThrows(SQLException.class, () -> {
            try (Connection connection = openConnection();
                 Statement statement = connection.createStatement()) {
                statement.executeUpdate(sql);
            }
        });
    }
}
