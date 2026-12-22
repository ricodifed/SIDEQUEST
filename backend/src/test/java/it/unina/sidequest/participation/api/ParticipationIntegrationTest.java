package it.unina.sidequest.participation.api;

import com.jayway.jsonpath.JsonPath;
import it.unina.sidequest.participation.domain.ParticipationStatus;
import it.unina.sidequest.participation.repository.ParticipationRepository;
import it.unina.sidequest.participation.service.DeadlineJob;
import it.unina.sidequest.support.ApiTestSupport;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** R04: accettazione e timer autorevole lato server. */
class ParticipationIntegrationTest extends ApiTestSupport {

    private static final int DURATION_MINUTES = 30;

    @Autowired private ParticipationRepository participations;
    @Autowired private DeadlineJob deadlineJob;

    private long publish(Cookie author, String mode, Integer minutes) throws Exception {
        String duration = minutes == null ? "" : "\"durationMinutes\":" + minutes + ",";
        long id = idOf(mvc.perform(post("/api/missions").cookie(author).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Missione a tempo","summary":"Presentazione della missione.",
                                 "category":"PUZZLE","mode":"%s",%s
                                 "objectives":[{"title":"Il nome della torre","points":10,"mandatory":true,
                                   "verificationType":"AUTO","expectedAnswer":"torre"}]}""".formatted(mode, duration)))
                .andExpect(status().isCreated()).andReturn());
        mvc.perform(post("/api/missions/{id}/publish", id).cookie(author)).andExpect(status().isOk());
        return id;
    }

    private long publishSecret(Cookie author) throws Exception {
        return publish(author, "TIMED_SECRET", DURATION_MINUTES);
    }

    private MvcResult accept(Cookie player, long missionId) throws Exception {
        return mvc.perform(post("/api/missions/{id}/participations", missionId).cookie(player))
                .andExpect(status().isCreated()).andReturn();
    }

    private static String read(MvcResult result, String path) throws Exception {
        return String.valueOf((Object) JsonPath.read(result.getResponse().getContentAsString(), path));
    }

    @Test
    void acceptingASecretMissionStartsTheServerTimerAndRevealsObjectives() throws Exception {
        long missionId = publishSecret(register().session());
        Cookie player = register().session();

        MvcResult result = mvc.perform(post("/api/missions/{id}/participations", missionId).cookie(player))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ACCEPTED"))
                .andExpect(jsonPath("$.remainingSeconds").value(DURATION_MINUTES * 60))
                .andExpect(jsonPath("$.acceptsProofs").value(true))
                .andExpect(jsonPath("$.objectives[0].title").value("Il nome della torre"))
                .andReturn();

        Instant acceptedAt = Instant.parse(read(result, "$.acceptedAt"));
        Instant deadline = Instant.parse(read(result, "$.deadline"));
        assertThat(deadline).isEqualTo(acceptedAt.plus(Duration.ofMinutes(DURATION_MINUTES)));
        assertThat(result.getResponse().getContentAsString()).doesNotContain("expectedAnswer", "\"torre\"");
        // Il dettaglio pubblico resta senza obiettivi anche dopo l'accettazione.
        mvc.perform(get("/api/missions/{id}", missionId).cookie(player))
                .andExpect(jsonPath("$.objectives").doesNotExist())
                .andExpect(jsonPath("$.availability").value("IN_PROGRESS"));
    }

    @Test
    void theParticipationTellsWhetherTheMissionIsStillInTheCatalogue() throws Exception {
        Cookie author = register().session();
        long missionId = publish(author, "ORDINARY", null);
        Cookie player = register().session();
        MvcResult accepted = accept(player, missionId);
        assertThat(read(accepted, "$.missionAvailable")).isEqualTo("true");

        mvc.perform(post("/api/missions/{id}/archive", missionId).cookie(author)).andExpect(status().isOk());

        mvc.perform(get("/api/participations/{id}", read(accepted, "$.id")).cookie(player))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.missionAvailable").value(false));
    }

    @Test
    void theClientCannotExtendTheTimer() throws Exception {
        long missionId = publishSecret(register().session());
        Account player = register();
        MvcResult accepted = accept(player.session(), missionId);
        long id = Long.parseLong(read(accepted, "$.id"));
        String deadline = read(accepted, "$.deadline");

        // 1. Una seconda accettazione con istanti e durata "comodi" nel corpo viene rifiutata.
        mvc.perform(post("/api/missions/{id}/participations", missionId).cookie(player.session())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"acceptedAt\":\"2999-01-01T00:00:00Z\",\"durationMinutes\":9999}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ALREADY_ACTIVE"));

        clock.advance(Duration.ofMinutes(10));

        // 2. Intestazioni con un orologio del client manomesso non contano.
        long afterForgedHeaders = remaining(mvc.perform(get("/api/participations/{id}", id).cookie(player.session())
                        .header("Date", "Fri, 01 Jan 2100 00:00:00 GMT")
                        .header("X-Client-Time", "2000-01-01T00:00:00Z"))
                .andExpect(jsonPath("$.deadline").value(deadline)).andReturn());

        // 3. Ricaricare la pagina non allunga il tempo.
        long afterReload = remaining(mvc.perform(get("/api/participations/{id}", id).cookie(player.session()))
                .andExpect(jsonPath("$.deadline").value(deadline)).andReturn());

        // 4. Una nuova sessione (altro dispositivo) vede la stessa scadenza.
        Cookie otherDevice = login(player.email(), PASSWORD);
        long afterOtherDevice = remaining(mvc.perform(get("/api/participations/{id}", id).cookie(otherDevice))
                .andExpect(jsonPath("$.deadline").value(deadline)).andReturn());

        // Sono passati 10 minuti (piu' i pochi millisecondi reali del test): il tempo residuo e' al massimo
        // 20 minuti e non risale mai tra una lettura e l'altra.
        assertThat(afterForgedHeaders).isBetween(20L * 60 - 5, 20L * 60);
        assertThat(afterReload).isLessThanOrEqualTo(afterForgedHeaders);
        assertThat(afterOtherDevice).isLessThanOrEqualTo(afterReload);
    }

    private static long remaining(MvcResult result) throws Exception {
        return Long.parseLong(read(result, "$.remainingSeconds"));
    }

    @Test
    void expiryIsAppliedWhenTheParticipationIsRead() throws Exception {
        long missionId = publishSecret(register().session());
        Cookie player = register().session();
        long id = Long.parseLong(read(accept(player, missionId), "$.id"));

        clock.advance(Duration.ofMinutes(DURATION_MINUTES));

        mvc.perform(get("/api/participations/{id}", id).cookie(player))
                .andExpect(jsonPath("$.status").value("EXPIRED"))
                .andExpect(jsonPath("$.remainingSeconds").value(0))
                .andExpect(jsonPath("$.acceptsProofs").value(false))
                .andExpect(jsonPath("$.score").value(0));
        assertThat(participations.findById(id).orElseThrow().getStatus()).isEqualTo(ParticipationStatus.EXPIRED);
        // Gli obiettivi sono gia' stati svelati: niente secondo tentativo (D9).
        mvc.perform(post("/api/missions/{id}/participations", missionId).cookie(player))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SECRET_ALREADY_ATTEMPTED"));
    }

    @Test
    void scheduledJobClosesExpiredParticipationsThatNobodyReads() throws Exception {
        long missionId = publishSecret(register().session());
        long id = Long.parseLong(read(accept(register().session(), missionId), "$.id"));

        assertThat(deadlineJob.run()).isZero();
        clock.advance(Duration.ofMinutes(DURATION_MINUTES).plusSeconds(1));

        assertThat(deadlineJob.run()).isGreaterThanOrEqualTo(1);
        assertThat(participations.findById(id).orElseThrow().getStatus()).isEqualTo(ParticipationStatus.EXPIRED);
    }

    @Test
    void acceptanceAndVisibilityRules() throws Exception {
        Account author = register();
        long missionId = publishSecret(author.session());
        Cookie player = register().session();
        long id = Long.parseLong(read(accept(player, missionId), "$.id"));

        mvc.perform(post("/api/missions/{id}/participations", missionId).cookie(author.session()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("OWN_MISSION"));
        mvc.perform(post("/api/missions/{id}/participations", missionId))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/missions/{id}/participations", 999_999).cookie(player))
                .andExpect(status().isNotFound());

        mvc.perform(get("/api/participations/{id}", id)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/participations/{id}", id).cookie(register().session()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/participations/{id}", id).cookie(author.session()))
                .andExpect(status().isOk());
        mvc.perform(post("/api/participations/{id}/abandon", id).cookie(author.session()))
                .andExpect(status().isForbidden());
    }

    @Test
    void abandoningAnOrdinaryMissionAllowsANewAttempt() throws Exception {
        long missionId = publish(register().session(), "ORDINARY", null);
        Cookie player = register().session();
        MvcResult first = accept(player, missionId);
        long id = Long.parseLong(read(first, "$.id"));
        assertThat(read(first, "$.remainingSeconds")).isEqualTo("null");

        mvc.perform(post("/api/participations/{id}/abandon", id).cookie(player))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ABANDONED"));
        mvc.perform(post("/api/participations/{id}/abandon", id).cookie(player))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_TRANSITION"));

        accept(player, missionId);
        mvc.perform(get("/api/me/participations").cookie(player))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].status").value("ACCEPTED"))
                .andExpect(jsonPath("$[1].status").value("ABANDONED"));
    }
}
