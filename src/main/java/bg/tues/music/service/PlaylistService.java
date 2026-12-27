package bg.tues.music.service;

import bg.tues.music.model.Playlist;
import bg.tues.music.model.Track;
import bg.tues.music.repository.PlaylistRepository;
import bg.tues.music.repository.TrackRepository;
import bg.tues.music.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
public class PlaylistService {
    private final PlaylistRepository playlistRepository;
    private final TrackRepository trackRepository;
    private final UserRepository userRepository;
    private final CurrentUser currentUser;

    public PlaylistService(
            PlaylistRepository playlistRepository,
            TrackRepository trackRepository,
            UserRepository userRepository,
            CurrentUser currentUser) {
        this.playlistRepository = Objects.requireNonNull(playlistRepository, "Playlist repository must not be null");
        this.trackRepository = Objects.requireNonNull(trackRepository, "Track repository must not be null");
        this.userRepository = Objects.requireNonNull(userRepository, "User repository must not be null");
        this.currentUser = Objects.requireNonNull(currentUser, "Current user must not be null");
    }

    public Playlist createPlaylist(String name) {
        if (name == null || name.isBlank()) {
            throw new InvalidInputException("Playlist name must not be blank");
        }

        String normalizedName = name.trim();
        long userId = currentUser.getId();
        if (playlistRepository.existsByUserIdAndName(userId, normalizedName)) {
            throw new InvalidInputException("Playlist name already exists: " + normalizedName);
        }

        return playlistRepository.save(new Playlist(
                userRepository.findById(userId).orElseThrow(),
                normalizedName));
    }

    public Playlist getPlaylist(long id) {
        return playlistRepository.findByIdAndUserId(id, currentUser.getId())
                .orElseThrow(() -> new PlaylistNotFoundException(id));
    }

    public List<Playlist> listPlaylists() {
        return playlistRepository.findAllByUserId(currentUser.getId());
    }

    public void deletePlaylist(long id) {
        if (!playlistRepository.existsByIdAndUserId(id, currentUser.getId())) {
            throw new PlaylistNotFoundException(id);
        }
        playlistRepository.deleteById(id);
    }

    @Transactional
    public Playlist addTrack(long playlistId, long trackId) {
        Playlist playlist = playlistRepository.findLockedByIdAndUserId(playlistId, currentUser.getId())
                .orElseThrow(() -> new PlaylistNotFoundException(playlistId));
        if (playlist.getTracks().stream().anyMatch(existing -> Objects.equals(existing.getId(), trackId))) {
            throw new InvalidInputException("This track is already in the playlist");
        }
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

}
