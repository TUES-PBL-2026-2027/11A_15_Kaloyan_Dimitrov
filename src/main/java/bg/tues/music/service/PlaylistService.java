package bg.tues.music.service;

import bg.tues.music.model.Playlist;
import bg.tues.music.model.Track;
import bg.tues.music.repository.PlaylistRepository;
import bg.tues.music.repository.TrackRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PlaylistService {
    private final PlaylistRepository playlistRepository;
    private final TrackRepository trackRepository;

    public PlaylistService(PlaylistRepository playlistRepository, TrackRepository trackRepository) {
        this.playlistRepository = playlistRepository;
        this.trackRepository = trackRepository;
    }

    public Playlist createPlaylist(String name) {
        if (name == null || name.isBlank()) {
            throw new InvalidInputException("Playlist name must not be blank");
        }

        String normalizedName = name.trim();
        if (playlistRepository.existsByName(normalizedName)) {
            throw new InvalidInputException("Playlist name already exists: " + normalizedName);
        }

        return playlistRepository.save(new Playlist(normalizedName));
    }

    public Playlist getPlaylist(long id) {
        return playlistRepository.findById(id)
                .orElseThrow(() -> new PlaylistNotFoundException(id));
    }

    public List<Playlist> listPlaylists() {
        return playlistRepository.findAll();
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
}
