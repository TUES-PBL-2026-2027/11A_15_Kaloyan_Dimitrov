package bg.tues.music.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "history")
public class HistoryEntry {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "track_id", nullable = false)
    private Track track;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "played_at", nullable = false)
    private Instant playedAt;

    protected HistoryEntry() {
    }

    public HistoryEntry(Track track, Instant playedAt) {
        if (track == null) {
            throw new IllegalArgumentException("Track must not be null");
        }
        if (playedAt == null) {
            throw new IllegalArgumentException("Played time must not be null");
        }
        this.track = track;
        this.playedAt = playedAt;
    }

    public HistoryEntry(User user, Track track, Instant playedAt) {
        if (user == null) {
            throw new IllegalArgumentException("User must not be null");
        }
        if (track == null) {
            throw new IllegalArgumentException("Track must not be null");
        }
        if (playedAt == null) {
            throw new IllegalArgumentException("Played time must not be null");
        }
        this.user = user;
        this.track = track;
        this.playedAt = playedAt;
    }

    public HistoryEntry(Track track, Instant playedAt, User user) {
        this(user, track, playedAt);
    }

    public Long getId() {
        return id;
    }

    public Track getTrack() {
        return track;
    }

    public Instant getPlayedAt() {
        return playedAt;
    }

    public User getUser() {
        return user;
    }
}
