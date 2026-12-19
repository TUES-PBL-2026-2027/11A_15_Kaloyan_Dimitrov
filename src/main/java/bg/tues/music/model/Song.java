package bg.tues.music.model;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("SONG")
public class Song extends Track {
    protected Song() {
    }

    public Song(String title, String creator, int durationSeconds, String audioPath) {
        super(title, creator, durationSeconds, audioPath);
    }
}
