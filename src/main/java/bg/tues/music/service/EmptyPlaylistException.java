package bg.tues.music.service;

public class EmptyPlaylistException extends MusicAppException {
    private static final long serialVersionUID = 1L;

    public EmptyPlaylistException() {
        super("The playlist has no tracks");
    }
}
