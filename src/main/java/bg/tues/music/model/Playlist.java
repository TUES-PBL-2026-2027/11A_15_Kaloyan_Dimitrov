package bg.tues.music.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@Table(name = "playlists")
public class Playlist {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false)
    private String name;

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToMany
    @JoinTable(
            name = "playlist_tracks",
            joinColumns = @JoinColumn(name = "playlist_id", nullable = false),
            inverseJoinColumns = @JoinColumn(name = "track_id", nullable = false))
    @OrderColumn(name = "position", nullable = false)
    private List<Track> tracks = new ArrayList<>();

    protected Playlist() {
    }

    public Playlist(String name) {
        this.name = requireName(name);
    }

    public Playlist(User user, String name) {
        if (user == null) {
            throw new IllegalArgumentException("User must not be null");
        }
        this.user = user;
        this.name = requireName(name);
    }

    public Playlist(String name, User user) {
        this(user, name);
    }

    private static String requireName(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Playlist name must not be blank");
        }
        return value.trim();
    }

    public void addTrack(Track track) {
        if (track == null) {
            throw new IllegalArgumentException("Track must not be null");
        }
        tracks.add(track);
    }

    public boolean removeTrack(Track track) {
        if (track == null) {
            throw new IllegalArgumentException("Track must not be null");
        }
        return tracks.remove(track);
    }

    public Track removeTrackAt(int position) {
        return tracks.remove(position);
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public User getUser() {
        return user;
    }

    public List<Track> getTracks() {
        return Collections.unmodifiableList(tracks);
    }
}
