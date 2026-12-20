package bg.tues.music.service;

public class TrackNotFoundException extends MusicAppException {
    private static final long serialVersionUID = 1L;

    public TrackNotFoundException(long id) {
        super("Track with id " + id + " was not found");
    }
}
