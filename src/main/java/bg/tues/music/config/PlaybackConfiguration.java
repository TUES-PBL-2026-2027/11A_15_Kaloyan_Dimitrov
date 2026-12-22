package bg.tues.music.config;

import bg.tues.music.service.PlaybackOrder;
import bg.tues.music.service.HistoryService;
import bg.tues.music.service.Player;
import bg.tues.music.service.SequentialOrder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.context.annotation.SessionScope;

@Configuration
public class PlaybackConfiguration {
    @Bean
    public PlaybackOrder playbackOrder() {
        return new SequentialOrder();
    }

    @Bean
    @SessionScope
    public Player player(PlaybackOrder playbackOrder, HistoryService historyService) {
        Player player = new Player(playbackOrder);
        player.addListener(historyService);
        return player;
    }
}
