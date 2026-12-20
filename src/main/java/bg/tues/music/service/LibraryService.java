package bg.tues.music.service;

import bg.tues.music.model.Track;
import bg.tues.music.repository.TrackRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class LibraryService {
    private final TrackRepository trackRepository;

    public LibraryService(TrackRepository trackRepository) {
        this.trackRepository = trackRepository;
    }

    public List<Track> listAll() {
        return trackRepository.findAll();
    }

    public Track getById(long id) {
        return trackRepository.findById(id)
                .orElseThrow(() -> new TrackNotFoundException(id));
    }

    public List<Track> search(String text) {
        if (text == null || text.isBlank()) {
            throw new InvalidInputException("Search text must not be blank");
        }

        String query = text.trim();
        return trackRepository.findByTitleContainingIgnoreCaseOrCreatorContainingIgnoreCase(query, query);
    }
}
