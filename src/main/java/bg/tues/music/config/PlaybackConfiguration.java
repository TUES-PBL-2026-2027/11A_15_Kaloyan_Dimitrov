package bg.tues.music.config;

import bg.tues.music.service.PlaybackOrder;
import bg.tues.music.service.SequentialOrder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class PlaybackConfiguration {
    @Bean
    public PlaybackOrder playbackOrder() {
        return new SequentialOrder();
    }
}
