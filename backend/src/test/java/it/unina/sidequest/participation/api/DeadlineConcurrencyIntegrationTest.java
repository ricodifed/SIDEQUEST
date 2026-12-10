package it.unina.sidequest.participation.api;

import it.unina.sidequest.support.ApiTestSupport;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Allo scadere del tempo piu' schede o dispositivi rileggono insieme: una sola chiude, nessuna riceve un errore. */
class DeadlineConcurrencyIntegrationTest extends ApiTestSupport {

    @Test
    void simultaneousReadsAtTheDeadlineAllSucceedAndCloseOnce() throws Exception {
        Cookie author = register().session();
        Cookie player = register().session();
        long missionId = idOf(mvc.perform(post("/api/missions").cookie(author).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"title":"Missione breve","summary":"Presentazione della missione.","category":"PUZZLE",
                         "mode":"TIMED_SECRET","durationMinutes":1,
                         "objectives":[{"title":"Foto","points":10,"mandatory":true,"verificationType":"REVIEW"}]}"""))
                .andExpect(status().isCreated()).andReturn());
        mvc.perform(post("/api/missions/{id}/publish", missionId).cookie(author)).andExpect(status().isOk());
        long id = idOf(mvc.perform(post("/api/missions/{id}/participations", missionId).cookie(player))
                .andExpect(status().isCreated()).andReturn());
        clock.advance(Duration.ofMinutes(2));

        List<Callable<Integer>> reads = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            reads.add(() -> mvc.perform(get("/api/participations/{id}", id).cookie(player)).andReturn().getResponse().getStatus());
            reads.add(() -> mvc.perform(get("/api/me/participations").cookie(player)).andReturn().getResponse().getStatus());
        }
        ExecutorService executor = Executors.newFixedThreadPool(reads.size());
        try {
            for (Future<Integer> read : executor.invokeAll(reads)) {
                assertThat(read.get()).isEqualTo(200);
            }
        } finally {
            executor.shutdownNow();
        }

        mvc.perform(get("/api/participations/{id}", id).cookie(player)).andExpect(jsonPath("$.status").value("EXPIRED"));
        mvc.perform(get("/api/notifications").cookie(player)).andExpect(jsonPath("$.items", hasSize(1)));
    }
}
