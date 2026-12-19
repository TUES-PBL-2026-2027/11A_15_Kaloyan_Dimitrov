package bg.tues.music;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import static org.junit.jupiter.api.Assertions.assertTrue;

class SampleTest {
    @Test
    void applicationIsConfiguredAsSpringBootApplication() {
        assertTrue(MusicApplication.class.isAnnotationPresent(SpringBootApplication.class));
    }
}
