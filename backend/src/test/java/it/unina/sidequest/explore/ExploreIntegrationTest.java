package it.unina.sidequest.explore;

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
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** R03 e requisito TECWEB 4: catalogo pubblico, filtri e riservatezza degli obiettivi segreti. */
class ExploreIntegrationTest extends ApiTestSupport {

    @Autowired private MissionRepository missions;
    @Autowired private ParticipationRepository participations;
    @Autowired private UserRepository users;
    @Autowired private TransactionTemplate tx;

    private static final String SECRET_OBJECTIVE = "Obiettivo segretissimo";
    private static final String SECRET_ANSWER = "parolasegreta";

    /** Crea e pubblica una missione con un titolo unico; restituisce l'id. */
    private long publishMission(Cookie author, String title, String mode, String extra) throws Exception {
        String body = """
                {"title":"%s","summary":"Presentazione pubblica della missione.","category":"PUZZLE",
                 "mode":"%s",%s"location":{"latitude":40.85,"longitude":14.26},
                 "objectives":[{"title":"%s","description":"Dettagli riservati","points":10,"mandatory":true,
                   "verificationType":"AUTO","expectedAnswer":"%s"}]}"""
                .formatted(title, mode, extra, SECRET_OBJECTIVE, SECRET_ANSWER);
        long id = idOf(mvc.perform(post("/api/missions").cookie(author)
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isCreated()).andReturn());
        mvc.perform(post("/api/missions/{id}/publish", id).cookie(author)).andExpect(status().isOk());
        return id;
    }

    private static String unique(String prefix) {
        return prefix + " " + UUID.randomUUID().toString().substring(0, 8);
    }

    private void assertNoSecretContent(String json) {
        assertThat(json).doesNotContain(SECRET_OBJECTIVE, SECRET_ANSWER, "Dettagli riservati", "expectedAnswer");
    }

    @Test
    void secretObjectivesNeverReachTheClientBeforeAcceptance() throws Exception {
        Account author = register();
        String title = unique("Segreta");
        long id = publishMission(author.session(), title, "TIMED_SECRET", "\"durationMinutes\":15,");
        Cookie stranger = register().session();

        for (Cookie viewer : new Cookie[]{null, stranger}) {
            var list = get("/api/missions").param("q", title);
            var map = get("/api/missions/map").param("q", title);
            var detail = get("/api/missions/{id}", id);
            if (viewer != null) {
                list.cookie(viewer);
                map.cookie(viewer);
                detail.cookie(viewer);
            }
            assertNoSecretContent(mvc.perform(list).andExpect(status().isOk())
                    .andExpect(jsonPath("$.items[0].title").value(title))
                    .andReturn().getResponse().getContentAsString());
            assertNoSecretContent(mvc.perform(map).andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].id").value(id))
                    .andReturn().getResponse().getContentAsString());
            assertNoSecretContent(mvc.perform(detail).andExpect(status().isOk())
                    .andExpect(jsonPath("$.summary").value("Presentazione pubblica della missione."))
                    .andExpect(jsonPath("$.durationMinutes").value(15))
                    .andExpect(jsonPath("$.objectivesCount").value(1))
                    .andExpect(jsonPath("$.objectives").doesNotExist())
                    .andReturn().getResponse().getContentAsString());
        }
    }

    @Test
    void ordinaryMissionShowsObjectivesButNeverTheExpectedAnswer() throws Exception {
        long id = publishMission(register().session(), unique("Ordinaria"), "ORDINARY", "");

        String json = mvc.perform(get("/api/missions/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.objectives[0].title").value(SECRET_OBJECTIVE))
                .andExpect(jsonPath("$.objectives[0].verificationType").value("AUTO"))
                .andReturn().getResponse().getContentAsString();
        assertThat(json).doesNotContain(SECRET_ANSWER, "expectedAnswer");
    }

    @Test
    void draftsAndArchivedMissionsAreNotInTheCatalog() throws Exception {
        Account author = register();
        String draftTitle = unique("Bozza");
        long draft = idOf(mvc.perform(post("/api/missions").cookie(author.session())
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"title":"%s","summary":"Non ancora pubblicata.","category":"CREATIVE","mode":"ORDINARY",
                         "objectives":[{"title":"x","points":1,"mandatory":true,"verificationType":"REVIEW"}]}"""
                        .formatted(draftTitle))).andReturn());
        long archived = publishMission(author.session(), unique("Archiviata"), "ORDINARY", "");
        mvc.perform(post("/api/missions/{id}/archive", archived).cookie(author.session())).andExpect(status().isOk());

        mvc.perform(get("/api/missions/{id}", draft)).andExpect(status().isNotFound());
        mvc.perform(get("/api/missions/{id}", archived)).andExpect(status().isNotFound());
        mvc.perform(get("/api/missions").param("q", draftTitle)).andExpect(jsonPath("$.totalItems").value(0));
        // La vista dell'autore resta protetta anche se condivide il prefisso con il catalogo pubblico.
        mvc.perform(get("/api/missions/{id}/manage", draft)).andExpect(status().isUnauthorized());
    }

    @Test
    void keywordSearchIsCaseInsensitiveAndCoversPlaceNameAndCategory() throws Exception {
        mvc.perform(get("/api/missions").param("q", "QUARTIERI spagnoli"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].title", hasItem("I murales dei Quartieri Spagnoli")));
        mvc.perform(get("/api/missions").param("q", "lungomare caracciolo"))
                .andExpect(jsonPath("$.items[*].title", hasItem("Tramonto segreto sul lungomare")));
        mvc.perform(get("/api/missions").param("category", "CREATIVE"))
                .andExpect(jsonPath("$.items[*].category", not(hasItem("PUZZLE"))))
                .andExpect(jsonPath("$.items[*].title", hasItem("Sfida creativa: un haiku sulla citta'")));
        // I caratteri speciali di LIKE vengono cercati alla lettera.
        mvc.perform(get("/api/missions").param("q", "%")).andExpect(jsonPath("$.totalItems").value(0));
        mvc.perform(get("/api/missions").param("category", "NOT_A_CATEGORY")).andExpect(status().isBadRequest());
    }

    @Test
    void availabilityReflectsTheViewerAndCanBeUsedAsFilter() throws Exception {
        Account author = register();
        Account player = register();
        String title = unique("Disponibile");
        long id = publishMission(author.session(), title, "ORDINARY", "");

        mvc.perform(get("/api/missions/{id}", id)).andExpect(jsonPath("$.availability").value("AVAILABLE"));
        mvc.perform(get("/api/missions/{id}", id).cookie(author.session()))
                .andExpect(jsonPath("$.availability").value("OWN"));
        mvc.perform(get("/api/missions").cookie(author.session()).param("q", title).param("available", "true"))
                .andExpect(jsonPath("$.totalItems").value(0));
        mvc.perform(get("/api/missions").cookie(player.session()).param("q", title).param("available", "true"))
                .andExpect(jsonPath("$.totalItems").value(1));

        Long participationId = tx.execute(s -> participations.save(Participation.accept(
                missions.findById(id).orElseThrow(), users.findById(player.id()).orElseThrow(),
                List.of(), Instant.now())).getId());

        mvc.perform(get("/api/missions/{id}", id).cookie(player.session()))
                .andExpect(jsonPath("$.availability").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.participationId").value(participationId));
        mvc.perform(get("/api/missions").cookie(player.session()).param("q", title).param("available", "true"))
                .andExpect(jsonPath("$.totalItems").value(0));
    }
}
