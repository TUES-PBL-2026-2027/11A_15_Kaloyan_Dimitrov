package bg.tues.music.service;

import bg.tues.music.model.Playlist;
import bg.tues.music.model.Track;
import bg.tues.music.repository.PlaylistRepository;
import bg.tues.music.repository.TrackRepository;
import bg.tues.music.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PlaylistService {
    private final PlaylistRepository playlistRepository;
    private final TrackRepository trackRepository;
    private final UserRepository userRepository;
    private final CurrentUser currentUser;

    @Autowired
    public PlaylistService(
            PlaylistRepository playlistRepository,
            TrackRepository trackRepository,
            UserRepository userRepository,
            CurrentUser currentUser) {
        this.playlistRepository = playlistRepository;
        this.trackRepository = trackRepository;
        this.userRepository = userRepository;
        this.currentUser = currentUser;
    }

    public PlaylistService(
            PlaylistRepository playlistRepository,
            TrackRepository trackRepository) {
        this.playlistRepository = playlistRepository;
        this.trackRepository = trackRepository;
        this.userRepository = null;
        this.currentUser = () -> 0L;
    }

    public Playlist createPlaylist(String name) {
        if (name == null || name.isBlank()) {
            throw new InvalidInputException("Playlist name must not be blank");
        }

        String normalizedName = name.trim();
        long userId = currentUserId();
        if (userId != 0L && playlistRepository.existsByUserIdAndName(userId, normalizedName)) {
            throw new InvalidInputException("Playlist name already exists: " + normalizedName);
        }
        if (userId == 0L && playlistRepository.existsByName(normalizedName)) {
            throw new InvalidInputException("Playlist name already exists: " + normalizedName);
        }

        if (userId == 0L) {
            return playlistRepository.save(new Playlist(normalizedName));
        }
        return playlistRepository.save(new Playlist(
                userRepository.findById(userId).orElseThrow(),
                normalizedName));
    }

    public Playlist getPlaylist(long id) {
        long userId = currentUserId();
        if (userId == 0L) {
            return playlistRepository.findById(id)
                    .orElseThrow(() -> new PlaylistNotFoundException(id));
        }
        return playlistRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new PlaylistNotFoundException(id));
    }

    public List<Playlist> listPlaylists() {
        long userId = currentUserId();
        return userId == 0L
                ? playlistRepository.findAll()
                : playlistRepository.findAllByUserId(userId);
    }

    public void deletePlaylist(long id) {
        long userId = currentUserId();
        boolean exists = userId == 0L
                ? playlistRepository.existsById(id)
                : playlistRepository.existsByIdAndUserId(id, userId);
        if (!exists) {
            throw new PlaylistNotFoundException(id);
        }
        playlistRepository.deleteById(id);
    }

    public Playlist addTrack(long playlistId, long trackId) {
        Playlist playlist = getPlaylist(playlistId);
        Track track = trackRepository.findById(trackId)
                .orElseThrow(() -> new TrackNotFoundException(trackId));
        playlist.addTrack(track);
        return playlistRepository.save(playlist);
    }

    public Playlist removeTrack(long playlistId, int position) {
        Playlist playlist = getPlaylist(playlistId);
        if (position < 0 || position >= playlist.getTracks().size()) {
            throw new InvalidInputException("Track position is outside the playlist");
        }
        playlist.removeTrackAt(position);
        return playlistRepository.save(playlist);
    }

    private long currentUserId() {
        return currentUser == null ? 0L : currentUser.getId();
    }
}
