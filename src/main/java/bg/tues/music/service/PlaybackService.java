package bg.tues.music.service;

import org.springframework.stereotype.Service;

@Service
public class PlaybackService {
    private final LibraryService libraryService;
    private final PlaylistService playlistService;
    private final Player player;

    public PlaybackService(LibraryService libraryService, PlaylistService playlistService, Player player) {
        this.libraryService = libraryService;
        this.playlistService = playlistService;
        this.player = player;
    }

    public void playTrack(long trackId) {
        player.playQueue(libraryService.listAll(), libraryService.getById(trackId));
    }

    public void playPlaylist(long playlistId) {
        player.playPlaylist(playlistService.getPlaylist(playlistId));
    }

    public boolean next() {
        return player.next().isPresent();
    }

    public boolean previous() {
        return player.previous().isPresent();
    }

    public void setOrder(PlaybackOrderType order) {
        player.setPlaybackOrderType(order);
    }

    public Player getPlayer() {
        return player;
    }
}
