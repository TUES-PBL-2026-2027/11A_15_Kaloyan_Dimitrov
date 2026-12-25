package bg.tues.music;

import bg.tues.music.service.LibraryService;
import bg.tues.music.web.TrackController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TrackController.class)
@AutoConfigureMockMvc(addFilters = false)
class StaticResourcesTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LibraryService libraryService;

    @Test
    void servesIndexAndStaticAssets() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("index.html"));

        mockMvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<title>TuesTune")))
                .andExpect(content().string(containsString("/js/library.js")))
                .andExpect(content().string(containsString("/css/styles.css")));

        mockMvc.perform(get("/login.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Log in")));

        mockMvc.perform(get("/register.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Create account")));

        mockMvc.perform(get("/js/auth.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/api/auth/login")));

        mockMvc.perform(get("/js/library.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("loadLibrary")));

        mockMvc.perform(get("/css/styles.css"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("--page")));
    }
}
