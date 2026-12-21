package bg.tues.music.web;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record AddTrackRequest(
        @NotNull(message = "Track id must be provided")
        @Positive(message = "Track id must be positive")
        Long trackId) {
}
