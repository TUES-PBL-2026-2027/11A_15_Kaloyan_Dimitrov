package bg.tues.music;

import bg.tues.music.model.HistoryEntry;
import bg.tues.music.model.Playlist;
import bg.tues.music.model.Podcast;
import bg.tues.music.model.Song;
import bg.tues.music.model.User;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TrackValidationTest {
    @Test
    void userRejectsBlankFieldsButDoesNotExposePasswordHash() {
        IllegalArgumentException blankUsername = assertThrows(
                IllegalArgumentException.class,
                () -> new User(" ", "hash"));
        assertEquals("Username must not be blank", blankUsername.getMessage());

        IllegalArgumentException blankHash = assertThrows(
                IllegalArgumentException.class,
                () -> new User("listener", "\t"));
        assertEquals("Password hash must not be blank", blankHash.getMessage());

        User user = new User("listener", "secret-hash");
        assertEquals("listener", user.getUsername());
    }
    @Test
    void songRejectsBlankFieldsAndNonPositiveDuration() {
        assertInvalidSong(" ", "Creator", 30, "song.mp3", "Title must not be blank");
        assertInvalidSong("Title", " ", 30, "song.mp3", "Creator must not be blank");
        assertInvalidSong("Title", "Creator", 30, "\t", "Audio path must not be blank");
        assertInvalidSong("Title", "Creator", 0, "song.mp3", "Duration must be greater than zero");
        assertInvalidSong("Title", "Creator", -1, "song.mp3", "Duration must be greater than zero");
    }

    @Test
    void podcastRejectsInvalidTrackFields() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new Podcast("Episode", "  ", 60, "episode.mp3"));

        assertEquals("Creator must not be blank", exception.getMessage());
    }

    @Test
    void playlistRejectsBlankNameAndNullTracks() {
        IllegalArgumentException blankName = assertThrows(
                IllegalArgumentException.class,
                () -> new Playlist(" \t "));
        assertEquals("Playlist name must not be blank", blankName.getMessage());

        Playlist playlist = new Playlist("Favorites");
        IllegalArgumentException addNull = assertThrows(
                IllegalArgumentException.class,
                () -> playlist.addTrack(null));
        assertEquals("Track must not be null", addNull.getMessage());

        IllegalArgumentException removeNull = assertThrows(
                IllegalArgumentException.class,
                () -> playlist.removeTrack(null));
        assertEquals("Track must not be null", removeNull.getMessage());
    }

    @Test
    void historyEntryRejectsMissingTrackOrPlayedTime() {
        Instant playedAt = Instant.parse("2026-01-01T00:00:00Z");
        IllegalArgumentException missingTrack = assertThrows(
                IllegalArgumentException.class,
                () -> new HistoryEntry(null, playedAt));
        assertEquals("Track must not be null", missingTrack.getMessage());

        Song song = new Song("Song", "Creator", 30, "song.mp3");
        IllegalArgumentException missingTime = assertThrows(
                IllegalArgumentException.class,
                () -> new HistoryEntry(song, null));
        assertEquals("Played time must not be null", missingTime.getMessage());
    }

    private static void assertInvalidSong(
            String title,
            String creator,
            int durationSeconds,
            String audioPath,
            String expectedMessage) {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new Song(title, creator, durationSeconds, audioPath));
        assertEquals(expectedMessage, exception.getMessage());
    }
}
