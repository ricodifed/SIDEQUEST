package it.unina.sidequest.participation.demo;

import com.jayway.jsonpath.JsonPath;
import it.unina.sidequest.demo.DemoDataSeederAccess;
import it.unina.sidequest.support.ApiTestSupport;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** I dati demo contengono missioni gia' svolte da altri utenti, con tutti gli esiti possibili. */
class ParticipationDemoSeederIntegrationTest extends ApiTestSupport {

    private List<Map<String, Object>> participationsOf(String email) throws Exception {
        Cookie session = login(email, DemoDataSeederAccess.demoPassword());
        String json = mvc.perform(get("/api/me/participations").cookie(session))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$[*]");
    }

    private static String statusOf(List<Map<String, Object>> list, String mission) {
        return list.stream().filter(p -> mission.equals(p.get("missionTitle")))
                .map(p -> (String) p.get("status")).findFirst().orElseThrow();
    }

    @Test
    void otherUsersHaveCompletedFailedAndAbandonedTheDemoMissions() throws Exception {
        List<Map<String, Object>> anna = participationsOf("anna.romano@sidequest.test");
        assertThat(statusOf(anna, ParticipationDemoSeeder.CASTLE)).isEqualTo("COMPLETED");
        assertThat(statusOf(anna, ParticipationDemoSeeder.MURALS)).isEqualTo("ABANDONED");
        assertThat(statusOf(anna, ParticipationDemoSeeder.SUNSET)).isEqualTo("EXPIRED");
        assertThat(statusOf(anna, ParticipationDemoSeeder.HAIKU)).isEqualTo("IN_PROGRESS");

        List<Map<String, Object>> giulia = participationsOf("giulia.esposito@sidequest.test");
        assertThat(statusOf(giulia, ParticipationDemoSeeder.HISTORIC)).isEqualTo("EXPIRED");
        assertThat(statusOf(giulia, ParticipationDemoSeeder.HAIKU)).isEqualTo("COMPLETED");
        assertThat(statusOf(giulia, ParticipationDemoSeeder.POMPEII)).isEqualTo("IN_PROGRESS");

        List<Map<String, Object>> marco = participationsOf("marco.russo@sidequest.test");
        assertThat(statusOf(marco, ParticipationDemoSeeder.MURALS)).isEqualTo("COMPLETED");
        assertThat(marco.stream().filter(p -> ParticipationDemoSeeder.MURALS.equals(p.get("missionTitle")))
                .map(p -> p.get("score"))).containsExactly(50);
    }

    @Test
    void theAuthorFindsTheProofStillWaitingForReview() throws Exception {
        Cookie marco = login("marco.russo@sidequest.test", DemoDataSeederAccess.demoPassword());
        String json = mvc.perform(get("/api/me/reviews").cookie(marco))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        List<String> participants = JsonPath.read(json, "$[?(@.missionTitle == \"%s\")].participantNickname"
                .formatted(ParticipationDemoSeeder.HAIKU));
        assertThat(participants).contains("anna.romano");
    }
}
