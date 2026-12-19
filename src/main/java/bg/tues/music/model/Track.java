package bg.tues.music.model;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.DiscriminatorType;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.Table;

@Entity
@Table(name = "tracks")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "type", discriminatorType = DiscriminatorType.STRING)
public abstract class Track {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "title", nullable = false)
    private String title;

    @Column(name = "creator", nullable = false)
    private String creator;

    @Column(name = "duration_seconds", nullable = false)
    private int durationSeconds;

    @Column(name = "audio_path", nullable = false)
    private String audioPath;

    protected Track() {
    }

    protected Track(String title, String creator, int durationSeconds, String audioPath) {
        this.title = requireText(title, "Title");
        this.creator = requireText(creator, "Creator");
        if (durationSeconds <= 0) {
            throw new IllegalArgumentException("Duration must be greater than zero");
        }
        this.durationSeconds = durationSeconds;
        this.audioPath = requireText(audioPath, "Audio path");
    }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return value.trim();
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getCreator() {
        return creator;
    }

    public int getDurationSeconds() {
        return durationSeconds;
    }

    public String getAudioPath() {
        return audioPath;
    }
}
