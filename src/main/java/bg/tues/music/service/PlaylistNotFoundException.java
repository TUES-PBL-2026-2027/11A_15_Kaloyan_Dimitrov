package bg.tues.music.service;

public class PlaylistNotFoundException extends MusicAppException {
    private static final long serialVersionUID = 1L;

    public PlaylistNotFoundException(long id) {
        super("Playlist with id " + id + " was not found");
    }
}
