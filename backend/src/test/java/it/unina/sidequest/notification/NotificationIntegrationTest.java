package it.unina.sidequest.notification;

import com.jayway.jsonpath.JsonPath;
import it.unina.sidequest.participation.service.DeadlineJob;
import it.unina.sidequest.support.ApiTestSupport;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** R06: notifiche persistite per gli eventi rilevanti e consegnate in tempo reale via SSE. */
class NotificationIntegrationTest extends ApiTestSupport {

    @Autowired private DeadlineJob deadlineJob;

    private long publish(Cookie author, String mode, Integer minutes) throws Exception {
        String duration = minutes == null ? "" : "\"durationMinutes\":" + minutes + ",";
        long id = idOf(mvc.perform(post("/api/missions").cookie(author).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Missione notificata","summary":"Presentazione della missione.",
                                 "category":"CREATIVE","mode":"%s",%s
                                 "objectives":[{"title":"Foto ricordo","points":15,"mandatory":true,"verificationType":"REVIEW"}]}"""
                                .formatted(mode, duration)))
                .andExpect(status().isCreated()).andReturn());
        mvc.perform(post("/api/missions/{id}/publish", id).cookie(author)).andExpect(status().isOk());
        return id;
    }

    private MvcResult accept(Cookie player, long missionId) throws Exception {
        return mvc.perform(post("/api/missions/{id}/participations", missionId).cookie(player))
                .andExpect(status().isCreated()).andReturn();
    }

    private List<String> types(Cookie who) throws Exception {
        return JsonPath.read(mvc.perform(get("/api/notifications").cookie(who)).andReturn()
                .getResponse().getContentAsString(), "$.items[*].type");
    }

    @Test
    void acceptanceNotifiesTheAuthorAndCanBeMarkedRead() throws Exception {
        Account author = register();
        Account player = register();
        long missionId = publish(author.session(), "ORDINARY", null);
        accept(player.session(), missionId);

        MvcResult list = mvc.perform(get("/api/notifications").cookie(author.session()))
                .andExpect(jsonPath("$.items[0].type").value("MISSION_ACCEPTED"))
                .andExpect(jsonPath("$.items[0].message").value(org.hamcrest.Matchers.containsString(player.nickname())))
                .andExpect(jsonPath("$.items[0].missionId").value(missionId))
                .andExpect(jsonPath("$.items[0].read").value(false))
                .andReturn();
        long notificationId = ((Number) JsonPath.read(list.getResponse().getContentAsString(), "$.items[0].id")).longValue();
        mvc.perform(get("/api/notifications/unread-count").cookie(author.session()))
                .andExpect(jsonPath("$.unread").value(1));

        // Un altro utente non puo' toccare la notifica: per lui non esiste.
        mvc.perform(post("/api/notifications/{id}/read", notificationId).cookie(player.session()))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/notifications/{id}/read", notificationId).cookie(author.session()))
                .andExpect(jsonPath("$.read").value(true));
        mvc.perform(get("/api/notifications/unread-count").cookie(author.session()))
                .andExpect(jsonPath("$.unread").value(0));
    }

    @Test
    void reviewFlowNotifiesBothSides() throws Exception {
        Account author = register();
        Account player = register();
        long missionId = publish(author.session(), "ORDINARY", null);
        MvcResult accepted = accept(player.session(), missionId);
        long participationId = idOf(accepted);
        long objectiveId = ((Number) JsonPath.read(accepted.getResponse().getContentAsString(),
                "$.objectives[0].id")).longValue();

        mvc.perform(multipart("/api/participations/{id}/objectives/{o}/proof", participationId, objectiveId)
                .param("text", "Eccola").cookie(player.session())).andExpect(status().isOk());
        assertThat(types(author.session())).contains("PROOF_SUBMITTED");

        mvc.perform(post("/api/participations/{id}/objectives/{o}/review", participationId, objectiveId)
                        .cookie(author.session()).contentType(MediaType.APPLICATION_JSON).content("{\"approved\":true}"))
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        assertThat(types(player.session())).contains("PROOF_VERIFIED", "PARTICIPATION_STATUS_CHANGED");
        mvc.perform(get("/api/notifications").cookie(player.session()))
                .andExpect(jsonPath("$.items[?(@.type == 'PARTICIPATION_STATUS_CHANGED')].message",
                        org.hamcrest.Matchers.hasItem(org.hamcrest.Matchers.containsString("15 punti"))));
        assertThat(types(author.session())).contains("PARTICIPATION_STATUS_CHANGED");
    }

    @Test
    void expiryClosedByTheJobNotifiesTheParticipant() throws Exception {
        Account author = register();
        Account player = register();
        accept(player.session(), publish(author.session(), "TIMED_SECRET", 10));

        clock.advance(Duration.ofMinutes(11));
        deadlineJob.run();

        mvc.perform(get("/api/notifications").cookie(player.session()))
                .andExpect(jsonPath("$.items[0].type").value("PARTICIPATION_STATUS_CHANGED"))
                .andExpect(jsonPath("$.items[0].message").value(org.hamcrest.Matchers.startsWith("Tempo scaduto")));
    }

    @Test
    void archivingNotifiesActiveParticipants() throws Exception {
        Account author = register();
        Account player = register();
        long missionId = publish(author.session(), "ORDINARY", null);
        accept(player.session(), missionId);

        mvc.perform(post("/api/missions/{id}/archive", missionId).cookie(author.session())).andExpect(status().isOk());

        assertThat(types(player.session())).contains("MISSION_STATUS_CHANGED");
    }

    @Test
    void notificationsArriveLiveOnTheSseStream() throws Exception {
        Account author = register();
        Account player = register();
        long missionId = publish(author.session(), "ORDINARY", null);

        MvcResult stream = mvc.perform(get("/api/notifications/stream").cookie(author.session())
                        .accept(MediaType.TEXT_EVENT_STREAM))
                .andExpect(request().asyncStarted())
                .andReturn();

        accept(player.session(), missionId);

        String events = stream.getResponse().getContentAsString();
        assertThat(events).contains("event:ready", "event:notification", "MISSION_ACCEPTED", player.nickname());
    }

    @Test
    void streamAndNotificationsRequireAuthentication() throws Exception {
        mvc.perform(get("/api/notifications/stream")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/notifications")).andExpect(status().isUnauthorized());
    }
}
