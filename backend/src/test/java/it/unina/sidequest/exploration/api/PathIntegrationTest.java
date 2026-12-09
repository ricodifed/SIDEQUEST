package it.unina.sidequest.exploration.api;

import com.jayway.jsonpath.JsonPath;
import it.unina.sidequest.support.ApiTestSupport;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** R19: composizione, pubblicazione, progresso, sblocco delle tappe e visibilita' dei percorsi. */
class PathIntegrationTest extends ApiTestSupport {

    private long mission(Cookie author, String title, boolean publish) throws Exception {
        long id = idOf(mvc.perform(post("/api/missions").cookie(author).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"%s","summary":"Una tappa del percorso di prova.","category":"PUZZLE",
                                 "mode":"ORDINARY","objectives":[{"title":"Risposta","points":10,"mandatory":true,
                                 "verificationType":"AUTO","expectedAnswer":"si"}]}""".formatted(title)))
                .andExpect(status().isCreated()).andReturn());
        if (publish) {
            mvc.perform(post("/api/missions/{id}/publish", id).cookie(author)).andExpect(status().isOk());
        }
        return id;
    }

    private static String body(String title, long... missionIds) {
        StringBuilder ids = new StringBuilder();
        for (long id : missionIds) {
            ids.append(ids.isEmpty() ? "" : ",").append(id);
        }
        return """
                {"title":"%s","summary":"Due missioni da fare una dopo l'altra.","missionIds":[%s]}"""
                .formatted(title, ids);
    }

    private long createPath(Cookie author, long... missionIds) throws Exception {
        return idOf(mvc.perform(post("/api/paths").cookie(author).contentType(MediaType.APPLICATION_JSON)
                        .content(body("Percorso di prova", missionIds)))
                .andExpect(status().isCreated()).andReturn());
    }

    /** Completa una missione ordinaria con obiettivo AUTO (risposta "si"). */
    private void complete(Cookie player, long missionId) throws Exception {
        MvcResult accepted = mvc.perform(post("/api/missions/{id}/participations", missionId).cookie(player))
                .andExpect(status().isCreated()).andReturn();
        long participation = idOf(accepted);
        long objective = ((Number) JsonPath.read(accepted.getResponse().getContentAsString(), "$.objectives[0].id")).longValue();
        mvc.perform(multipart("/api/participations/{id}/objectives/{o}/proof", participation, objective)
                        .param("text", "si").cookie(player))
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @Test
    void stepsUnlockInOrderAndProgressFollowsTheParticipations() throws Exception {
        Account creator = register();
        Account curator = register();
        Account player = register();
        long first = mission(creator.session(), "Prima tappa", true);
        long second = mission(creator.session(), "Seconda tappa", true);
        long pathId = createPath(curator.session(), first, second);
        mvc.perform(post("/api/paths/{id}/publish", pathId).cookie(curator.session()))
                .andExpect(jsonPath("$.status").value("PUBLISHED"));

        // Anonimo: il percorso e' pubblico, la prima tappa e' disponibile, la seconda bloccata.
        mvc.perform(get("/api/paths/{id}", pathId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.steps[0].missionTitle").value("Prima tappa"))
                .andExpect(jsonPath("$.steps[0].state").value("AVAILABLE"))
                .andExpect(jsonPath("$.steps[1].state").value("LOCKED"))
                .andExpect(jsonPath("$.percent").value(0));
        mvc.perform(get("/api/paths")).andExpect(jsonPath("$.items[*].id", hasItem((int) pathId)));

        complete(player.session(), first);

        mvc.perform(get("/api/paths/{id}", pathId).cookie(player.session()))
                .andExpect(jsonPath("$.steps[0].state").value("COMPLETED"))
                .andExpect(jsonPath("$.steps[0].participationId").isNumber())
                .andExpect(jsonPath("$.steps[1].state").value("AVAILABLE"))
                .andExpect(jsonPath("$.completedSteps").value(1))
                .andExpect(jsonPath("$.countableSteps").value(2))
                .andExpect(jsonPath("$.percent").value(50))
                .andExpect(jsonPath("$.nextStep").value(1))
                .andExpect(jsonPath("$.pathCompleted").value(false));

        // La seconda missione viene ritirata: per chi non l'ha fatta la tappa e' saltata e il percorso si chiude.
        mvc.perform(post("/api/missions/{id}/archive", second).cookie(creator.session())).andExpect(status().isOk());
        mvc.perform(get("/api/paths/{id}", pathId).cookie(player.session()))
                .andExpect(jsonPath("$.steps[1].state").value("WITHDRAWN"))
                .andExpect(jsonPath("$.steps[1].missionAvailable").value(false))
                .andExpect(jsonPath("$.countableSteps").value(1))
                .andExpect(jsonPath("$.pathCompleted").value(true));
    }

    @Test
    void compositionRulesAndPermissions() throws Exception {
        Account creator = register();
        Account curator = register();
        long published = mission(creator.session(), "Pubblicata", true);
        long other = mission(creator.session(), "Altra pubblicata", true);
        long draftMission = mission(creator.session(), "Bozza", false);

        mvc.perform(post("/api/paths").contentType(MediaType.APPLICATION_JSON).content(body("x", published, other)))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/paths").cookie(curator.session()).contentType(MediaType.APPLICATION_JSON)
                        .content(body("Con bozza", published, draftMission)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PATH_MISSION_NOT_AVAILABLE"));
        mvc.perform(post("/api/paths").cookie(curator.session()).contentType(MediaType.APPLICATION_JSON)
                        .content(body("Una sola tappa", published)))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/paths").cookie(curator.session()).contentType(MediaType.APPLICATION_JSON)
                        .content(body("Inesistente", published, 999_999)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MISSION_NOT_FOUND"));

        long pathId = createPath(curator.session(), published, other);
        // Una bozza esiste solo per l'autore.
        mvc.perform(get("/api/paths/{id}", pathId)).andExpect(status().isNotFound());
        mvc.perform(get("/api/paths/{id}", pathId).cookie(curator.session()))
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.own").value(true));
        mvc.perform(put("/api/paths/{id}", pathId).cookie(creator.session()).contentType(MediaType.APPLICATION_JSON)
                        .content(body("Non mio", published, other)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/me/paths").cookie(curator.session()))
                .andExpect(jsonPath("$[0].id").value(pathId));

        mvc.perform(post("/api/paths/{id}/publish", pathId).cookie(curator.session())).andExpect(status().isOk());
        mvc.perform(put("/api/paths/{id}", pathId).cookie(curator.session()).contentType(MediaType.APPLICATION_JSON)
                        .content(body("Dopo la pubblicazione", other, published)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PATH_NOT_EDITABLE"));
    }

    @Test
    void theAuthorsOwnMissionIsSkippedForThem() throws Exception {
        Account creator = register();
        Account curator = register();
        long theirs = mission(creator.session(), "Di un altro", true);
        long own = mission(curator.session(), "Mia", true);
        long pathId = createPath(curator.session(), own, theirs);
        mvc.perform(post("/api/paths/{id}/publish", pathId).cookie(curator.session())).andExpect(status().isOk());

        mvc.perform(get("/api/paths/{id}", pathId).cookie(curator.session()))
                .andExpect(jsonPath("$.steps[0].state").value("OWN"))
                .andExpect(jsonPath("$.steps[1].state").value("AVAILABLE"))
                .andExpect(jsonPath("$.countableSteps").value(1));
    }
}
