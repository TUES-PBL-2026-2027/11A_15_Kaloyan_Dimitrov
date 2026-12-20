package bg.tues.music.config;

import bg.tues.music.model.Podcast;
import bg.tues.music.model.Song;
import bg.tues.music.model.Track;
import bg.tues.music.repository.TrackRepository;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.core.io.ByteArrayResource;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.StreamSupport;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CatalogueSeederTest {
    @Test
    void importsValidRowsAndSkipsMalformedRowsFromCsvString() throws Exception {
        String csv = """
                type,title,creator,duration_seconds,audio_path
                SONG,Paper Satellites,Mira Solis,214,songs/sample-01.wav
                PODCAST,The Quiet Hour,Ada North,1800,podcasts/episode-01.wav
                SONG,Missing Creator, ,90,songs/bad.wav
                UNKNOWN,Invalid Type,Someone,120,songs/unknown.wav
                """;
        TrackRepository repository = mock(TrackRepository.class);
        when(repository.count()).thenReturn(0L);
        CatalogueSeeder seeder = seederFor(csv, repository);

        seeder.run(new DefaultApplicationArguments(new String[0]));

        verify(repository).saveAll(argThat(tracks -> {
            List<Track> savedTracks = StreamSupport.stream(tracks.spliterator(), false).toList();
            return savedTracks.size() == 2
                    && savedTracks.get(0) instanceof Song
                    && savedTracks.get(1) instanceof Podcast
                    && savedTracks.get(0).getTitle().equals("Paper Satellites")
                    && savedTracks.get(0).getCreator().equals("Mira Solis")
                    && savedTracks.get(0).getAudioPath().equals("songs/sample-01.wav")
                    && savedTracks.get(0).getDurationSeconds() == 214;
        }));
    }

    @Test
    void doesNotReadOrSaveCatalogueWhenTracksAlreadyExist() throws Exception {
        TrackRepository repository = mock(TrackRepository.class);
        when(repository.count()).thenReturn(1L);
        ByteArrayResource resource = mock(ByteArrayResource.class);
        CatalogueSeeder seeder = new CatalogueSeeder(repository, resource);

        seeder.run(new DefaultApplicationArguments(new String[0]));

        verify(repository, never()).saveAll(any());
        verify(resource, never()).getInputStream();
    }

    private static CatalogueSeeder seederFor(String csv, TrackRepository repository) {
        ByteArrayResource resource = new ByteArrayResource(csv.getBytes(StandardCharsets.UTF_8));
        return new CatalogueSeeder(repository, resource);
    }
}
