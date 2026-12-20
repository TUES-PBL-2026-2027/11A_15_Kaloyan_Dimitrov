package bg.tues.music.web;

import bg.tues.music.model.Track;
import bg.tues.music.service.LibraryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/tracks")
public class TrackController {
    private final LibraryService libraryService;

    public TrackController(LibraryService libraryService) {
        this.libraryService = libraryService;
    }

    @GetMapping
    public List<TrackResponse> listTracks(@RequestParam(required = false) String search) {
        List<Track> tracks = search == null
                ? libraryService.listAll()
                : libraryService.search(search);
        return tracks.stream()
                .map(TrackResponse::from)
                .toList();
    }

    @GetMapping("/{id}")
    public TrackResponse getTrack(@PathVariable long id) {
        return TrackResponse.from(libraryService.getById(id));
    }
}
