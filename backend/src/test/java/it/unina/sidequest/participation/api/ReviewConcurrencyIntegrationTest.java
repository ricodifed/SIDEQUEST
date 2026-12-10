package it.unina.sidequest.participation.api;

import com.jayway.jsonpath.JsonPath;
import it.unina.sidequest.support.ApiTestSupport;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.RepeatedTest;
import org.springframework.http.MediaType;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** L'autore approva insieme le ultime due prove: la missione si conclude, qualunque arrivi per seconda. */
class ReviewConcurrencyIntegrationTest extends ApiTestSupport {

    @RepeatedTest(5)
    void simultaneousApprovalsOfTheLastProofsCompleteTheMission() throws Exception {
        Cookie author = register().session();
        Cookie player = register().session();
        long missionId = idOf(mvc.perform(post("/api/missions").cookie(author).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"title":"Due foto","summary":"Presentazione della missione.","category":"PHOTOGRAPHY","mode":"ORDINARY",
                         "objectives":[{"title":"Prima","points":10,"mandatory":true,"verificationType":"REVIEW"},
                                       {"title":"Seconda","points":20,"mandatory":true,"verificationType":"REVIEW"}]}"""))
                .andExpect(status().isCreated()).andReturn());
        mvc.perform(post("/api/missions/{id}/publish", missionId).cookie(author)).andExpect(status().isOk());
        String accepted = mvc.perform(post("/api/missions/{id}/participations", missionId).cookie(player))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long id = ((Number) JsonPath.read(accepted, "$.id")).longValue();
        List<Number> objectives = JsonPath.read(accepted, "$.objectives[*].id");
        for (Number objective : objectives) {
            mvc.perform(multipart("/api/participations/{id}/objectives/{o}/proof", id, objective)
                    .param("text", "Ecco la prova").cookie(player)).andExpect(status().isOk());
        }

        List<Callable<Integer>> approvals = objectives.stream().<Callable<Integer>>map(objective -> () ->
                mvc.perform(post("/api/participations/{id}/objectives/{o}/review", id, objective).cookie(author)
                                .contentType(MediaType.APPLICATION_JSON).content("{\"approved\":true}"))
                        .andReturn().getResponse().getStatus()).toList();
        ExecutorService executor = Executors.newFixedThreadPool(approvals.size());
        try {
            for (Future<Integer> approval : executor.invokeAll(approvals)) {
                assertThat(approval.get()).isEqualTo(200);
            }
        } finally {
            executor.shutdownNow();
        }

        mvc.perform(get("/api/participations/{id}", id).cookie(player))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.score").value(30));
    }
}
