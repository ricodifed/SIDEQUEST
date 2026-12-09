package it.unina.sidequest.support;

import com.jayway.jsonpath.JsonPath;
import it.unina.sidequest.auth.security.SessionCookies;
import it.unina.sidequest.demo.DemoDataSeederAccess;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Base per i test d'integrazione delle API: stesso contesto Spring e stesso PostgreSQL
 * (Testcontainers) per tutte le classi, con helper per creare account e sessioni.
 */
// Il job di scadenza non parte da solo nei test: lo invocano i test che lo verificano.
@SpringBootTest(properties = {"sidequest.participations.deadline-check-ms=86400000",
        "sidequest.uploads.dir=target/test-uploads"})
@AutoConfigureMockMvc
@ActiveProfiles("demo")
@Import({PostgresTestcontainersConfig.class, TestClockConfig.class})
public abstract class ApiTestSupport {

    protected static final String PASSWORD = "Password123";

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected MutableClock clock;

    @AfterEach
    void resetClock() {
        clock.reset();
    }

    public record Account(long id, String email, String nickname, Cookie session) {
    }

    /** Registra un account nuovo e restituisce la sua sessione. */
    protected Account register() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String email = "u" + suffix + "@test.it";
        String nickname = "u" + suffix;
        MvcResult result = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","nickname":"%s","password":"%s"}""".formatted(email, nickname, PASSWORD)))
                .andExpect(status().isCreated())
                .andReturn();
        long id = ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.id")).longValue();
        return new Account(id, email, nickname, result.getResponse().getCookie(SessionCookies.NAME));
    }

    protected Cookie login(String email, String password) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s"}""".formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getCookie(SessionCookies.NAME);
    }

    protected Cookie demoAdmin() throws Exception {
        return login("luca.ferrari@sidequest.test", DemoDataSeederAccess.demoPassword());
    }

    protected static long idOf(MvcResult result) throws Exception {
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.id")).longValue();
    }
}
