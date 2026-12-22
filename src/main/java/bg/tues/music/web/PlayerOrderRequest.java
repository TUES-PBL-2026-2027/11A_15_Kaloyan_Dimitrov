package bg.tues.music.web;

import bg.tues.music.service.PlaybackOrderType;
import jakarta.validation.constraints.NotNull;

public record PlayerOrderRequest(@NotNull PlaybackOrderType order) {
}
