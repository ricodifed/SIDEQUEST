package it.unina.sidequest.mission.api;

import it.unina.sidequest.mission.repository.MissionRepository;
import it.unina.sidequest.participation.domain.Participation;
import it.unina.sidequest.participation.repository.ParticipationRepository;
import it.unina.sidequest.support.ApiTestSupport;
import it.unina.sidequest.user.repository.UserRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** R02: creazione, modifica, pubblicazione e archiviazione, con i controlli di ownership. */
class MissionAuthoringIntegrationTest extends ApiTestSupport {

    private static final String SECRET_MISSION = """
            {"title":"Foto al porto","summary":"Scatta foto del porto in poco tempo.",
             "category":"PHOTOGRAPHY","mode":"TIMED_SECRET","durationMinutes":20,
             "location":{"latitude":40.8359,"longitude":14.2488},"placeName":"Molo Beverello",
             "objectives":[
               {"title":"Nome del traghetto","points":10,"mandatory":true,"verificationType":"AUTO","expectedAnswer":"Partenope"},
               {"title":"Foto del faro","points":20,"mandatory":false,"verificationType":"REVIEW"}]}""";

    private static final String ORDINARY_MISSION = """
            {"title":"Missione modificata","summary":"Una nuova presentazione valida.",
             "category":"CREATIVE","mode":"ORDINARY",
             "objectives":[{"title":"Unico obiettivo","points":5,"mandatory":true,"verificationType":"REVIEW"}]}""";

    @Autowired private MissionRepository missions;
    @Autowired private ParticipationRepository participations;
    @Autowired private UserRepository users;
    @Autowired private TransactionTemplate tx;

    private long createMission(Cookie session) throws Exception {
        return idOf(mvc.perform(post("/api/missions").cookie(session)
                        .contentType(MediaType.APPLICATION_JSON).content(SECRET_MISSION))
                .andExpect(status().isCreated())
                .andReturn());
    }

    @Test
    void authorCreatesDraftAndSeesFullObjectives() throws Exception {
        Account author = register();

        mvc.perform(post("/api/missions").cookie(author.session())
                        .contentType(MediaType.APPLICATION_JSON).content(SECRET_MISSION))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.durationMinutes").value(20))
                .andExpect(jsonPath("$.location.latitude").value(40.8359))
                .andExpect(jsonPath("$.objectives.length()").value(2))
                .andExpect(jsonPath("$.objectives[0].expectedAnswer").value("Partenope"))
                .andExpect(jsonPath("$.editable").value(true));

        mvc.perform(get("/api/me/missions").cookie(author.session()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Foto al porto"))
                .andExpect(jsonPath("$[0].objectivesCount").value(2));
    }

    @Test
    void crossFieldRulesAreValidatedByTheServer() throws Exception {
        Account author = register();
        String secretWithoutDuration = SECRET_MISSION.replace("\"durationMinutes\":20,", "");
        String noMandatory = ORDINARY_MISSION.replace("\"mandatory\":true", "\"mandatory\":false");

        for (String body : List.of(secretWithoutDuration, noMandatory)) {
            mvc.perform(post("/api/missions").cookie(author.session())
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
        }
        mvc.perform(post("/api/missions").cookie(author.session())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"x\",\"objectives\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors.title").exists())
                .andExpect(jsonPath("$.errors.objectives").exists());
    }

    @Test
    void onlyTheAuthorCanManageAndAnonymousIsRejected() throws Exception {
        Account author = register();
        Account other = register();
        long id = createMission(author.session());

        mvc.perform(post("/api/missions").contentType(MediaType.APPLICATION_JSON).content(SECRET_MISSION))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/missions/{id}/manage", id).cookie(other.session()))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/missions/{id}", id).cookie(other.session())
                        .contentType(MediaType.APPLICATION_JSON).content(ORDINARY_MISSION))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/missions/{id}/publish", id).cookie(other.session()))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/missions/{id}/archive", id).cookie(other.session()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/missions/{id}/manage", 999_999).cookie(author.session()))
                .andExpect(status().isNotFound());
    }

    @Test
    void publishIsAnExplicitTransitionThatCannotBeRepeated() throws Exception {
        Account author = register();
        long id = createMission(author.session());

        mvc.perform(post("/api/missions/{id}/publish", id).cookie(author.session()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.publishedAt").exists());
        mvc.perform(post("/api/missions/{id}/publish", id).cookie(author.session()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_TRANSITION"));
    }

    @Test
    void editingReplacesContentUntilSomeoneAccepts() throws Exception {
        Account author = register();
        Account player = register();
        long id = createMission(author.session());
        mvc.perform(post("/api/missions/{id}/publish", id).cookie(author.session())).andExpect(status().isOk());

        mvc.perform(put("/api/missions/{id}", id).cookie(author.session())
                        .contentType(MediaType.APPLICATION_JSON).content(ORDINARY_MISSION))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mode").value("ORDINARY"))
                .andExpect(jsonPath("$.durationMinutes").doesNotExist())
                .andExpect(jsonPath("$.objectives.length()").value(1));

        // Una partecipazione creata direttamente nel dominio (l'API di accettazione arriva con R04).
        tx.executeWithoutResult(s -> participations.save(Participation.accept(
                missions.findById(id).orElseThrow(), users.findById(player.id()).orElseThrow(),
                List.of(), Instant.now())));

        mvc.perform(get("/api/missions/{id}/manage", id).cookie(author.session()))
                .andExpect(jsonPath("$.editable").value(false))
                .andExpect(jsonPath("$.participantsCount").value(1));
        mvc.perform(put("/api/missions/{id}", id).cookie(author.session())
                        .contentType(MediaType.APPLICATION_JSON).content(SECRET_MISSION))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MISSION_ALREADY_STARTED"));
    }

    @Test
    void adminCanArchiveAnyMissionWithoutSeeingTheExpectedAnswers() throws Exception {
        Account author = register();
        long id = createMission(author.session());

        mvc.perform(post("/api/missions/{id}/archive", id).cookie(demoAdmin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ARCHIVED"))
                .andExpect(jsonPath("$.objectives").doesNotExist());
        mvc.perform(put("/api/missions/{id}", id).cookie(author.session())
                        .contentType(MediaType.APPLICATION_JSON).content(ORDINARY_MISSION))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MISSION_ARCHIVED"));
    }
}
