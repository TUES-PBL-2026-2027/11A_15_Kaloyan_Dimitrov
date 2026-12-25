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

    public PlaylistService(PlaylistRepository playlistRepository, TrackRepository trackRepository) {
        this.playlistRepository = playlistRepository;
        this.trackRepository = trackRepository;
        this.userRepository = null;
    }

    @Autowired
    public PlaylistService(
            PlaylistRepository playlistRepository,
            TrackRepository trackRepository,
            UserRepository userRepository) {
        this.playlistRepository = playlistRepository;
        this.trackRepository = trackRepository;
        this.userRepository = userRepository;
    }

    public Playlist createPlaylist(String name) {
        if (name == null || name.isBlank()) {
            throw new InvalidInputException("Playlist name must not be blank");
        }

        String normalizedName = name.trim();
        User user = demoUser();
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
        return playlistRepository.findById(id)
                .orElseThrow(() -> new PlaylistNotFoundException(id));
    }

    public List<Playlist> listPlaylists() {
        User user = demoUser();
        return user == null
                ? playlistRepository.findAll()
                : playlistRepository.findAllByUser(user);
    }

    public void deletePlaylist(long id) {
        if (!playlistRepository.existsById(id)) {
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

    private User demoUser() {
        return userRepository == null
                ? null
                : userRepository.findByUsername("demo").orElse(null);
    }
}
