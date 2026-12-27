package bg.tues.music;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class AuthSecurityIntegrationTest {
    private static final String USERNAME = "auth_security_test";
    private static final String PASSWORD = "NeverLogThis-987!";

    @Container
    private static final PostgreSQLContainer<?> DATABASE =
            new PostgreSQLContainer<>("postgres:17-alpine")
                    .withDatabaseName("tuestune_auth_security_test");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", DATABASE::getJdbcUrl);
        registry.add("spring.datasource.username", DATABASE::getUsername);
        registry.add("spring.datasource.password", DATABASE::getPassword);
    }

    @Test
    void anonymousTrackRequestIsUnauthorizedAndMutationWithoutCsrfIsForbidden() throws Exception {
        mockMvc.perform(get("/api/tracks"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"csrf_missing","password":"long-password"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void duplicateUsernameReturnsConflict() throws Exception {
        String request = """
                {"username":"duplicate_user","password":"valid-password"}
                """;

        mockMvc.perform(post("/api/auth/register")
                        .with(csrf().asHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/auth/register")
                        .with(csrf().asHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void registrationUsesServiceValidationForUsernameAndPassword() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .with(csrf().asHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"ab","password":"valid-password"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Username must be 3 to 30 letters, digits or underscores"));

        mockMvc.perform(post("/api/auth/register")
                        .with(csrf().asHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"valid_user","password":"short"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Password must be at least 8 characters"));
    }

    @Test
    void passwordIsBcryptAndNeverAppearsInResponsesOrLogs() throws Exception {
        Logger rootLogger = ((LoggerContext) LoggerFactory.getILoggerFactory())
                .getLogger(Logger.ROOT_LOGGER_NAME);
        ListAppender<ch.qos.logback.classic.spi.ILoggingEvent> appender = new ListAppender<>();
        appender.setContext((LoggerContext) LoggerFactory.getILoggerFactory());
        appender.start();
        rootLogger.addAppender(appender);

        try {
            MvcResult registration = mockMvc.perform(post("/api/auth/register")
                            .with(csrf().asHeader())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"auth_security_test","password":"NeverLogThis-987!"}
                                    """))
                    .andExpect(status().isCreated())
                    .andReturn();

            String storedHash = jdbcTemplate.queryForObject(
                    "SELECT password_hash FROM users WHERE username = ?",
                    String.class,
                    USERNAME);
            assertTrue(storedHash.matches("^\\$2[aby]\\$\\d{2}\\$.+"));
            assertFalse(storedHash.equals(PASSWORD));
            assertTrue(passwordEncoder.matches(PASSWORD, storedHash));

            MvcResult login = mockMvc.perform(post("/api/auth/login")
                            .with(csrf().asHeader())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"auth_security_test","password":"NeverLogThis-987!"}
                                    """))
                    .andExpect(status().isOk())
                    .andReturn();

            MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
            MvcResult currentUser = mockMvc.perform(get("/api/auth/me").session(session))
                    .andExpect(status().isOk())
                    .andReturn();
            List<String> responseBodies = List.of(
                    registration.getResponse().getContentAsString(),
                    login.getResponse().getContentAsString(),
                    currentUser.getResponse().getContentAsString());

            for (String response : responseBodies) {
                assertFalse(response.contains(PASSWORD));
                assertFalse(response.contains(storedHash));
            }
            for (var event : appender.list) {
                assertFalse(event.getFormattedMessage().contains(PASSWORD));
                assertFalse(event.getFormattedMessage().contains(storedHash));
            }
        } finally {
            rootLogger.detachAppender(appender);
            appender.stop();
        }
    }
}
