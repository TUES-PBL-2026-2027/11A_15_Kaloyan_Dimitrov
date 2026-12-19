package bg.tues.music.model;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("PODCAST")
public class Podcast extends Track {
    protected Podcast() {
    }

    public Podcast(String title, String creator, int durationSeconds, String audioPath) {
        super(title, creator, durationSeconds, audioPath);
    }
}
