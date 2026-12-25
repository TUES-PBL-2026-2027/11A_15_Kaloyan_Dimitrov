package bg.tues.music.service;

import bg.tues.music.model.Playlist;
import bg.tues.music.model.Track;
import bg.tues.music.model.User;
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
    private final AuthenticationService authenticationService;

    public PlaylistService(PlaylistRepository playlistRepository, TrackRepository trackRepository) {
        this.playlistRepository = playlistRepository;
        this.trackRepository = trackRepository;
        this.userRepository = null;
        this.authenticationService = null;
    }

    public PlaylistService(
            PlaylistRepository playlistRepository,
            TrackRepository trackRepository,
            UserRepository userRepository) {
        this.playlistRepository = playlistRepository;
        this.trackRepository = trackRepository;
        this.userRepository = userRepository;
        this.authenticationService = null;
    }

    @Autowired
    public PlaylistService(
            PlaylistRepository playlistRepository,
            TrackRepository trackRepository,
            AuthenticationService authenticationService) {
        this.playlistRepository = playlistRepository;
        this.trackRepository = trackRepository;
        this.userRepository = null;
        this.authenticationService = authenticationService;
    }

    public Playlist createPlaylist(String name) {
        if (name == null || name.isBlank()) {
            throw new InvalidInputException("Playlist name must not be blank");
        }

        String normalizedName = name.trim();
        User user = currentUser();
        if (user != null && playlistRepository.existsByUserAndName(user, normalizedName)) {
            throw new InvalidInputException("Playlist name already exists: " + normalizedName);
        }
        if (user == null && playlistRepository.existsByName(normalizedName)) {
            throw new InvalidInputException("Playlist name already exists: " + normalizedName);
        }

        return playlistRepository.save(user == null
                ? new Playlist(normalizedName)
                : new Playlist(user, normalizedName));
    }

    public Playlist getPlaylist(long id) {
        if (authenticationService != null) {
            User user = currentUser();
            return playlistRepository.findByIdAndUser(id, user)
                    .orElseThrow(() -> new PlaylistNotFoundException(id));
        }
        return playlistRepository.findById(id)
                .orElseThrow(() -> new PlaylistNotFoundException(id));
    }

    public List<Playlist> listPlaylists() {
        User user = currentUser();
        return user == null
                ? playlistRepository.findAll()
                : playlistRepository.findAllByUser(user);
    }

    public void deletePlaylist(long id) {
        boolean exists = authenticationService == null
                ? playlistRepository.existsById(id)
                : playlistRepository.existsByIdAndUser(id, currentUser());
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

    private User currentUser() {
        if (authenticationService != null) {
            return authenticationService.getCurrentUser();
        }
        if (userRepository != null) {
            return userRepository.findByUsername("demo").orElse(null);
        }
        return null;
    }
}
