package it.unina.sidequest.participation.api;

import com.jayway.jsonpath.JsonPath;
import it.unina.sidequest.support.ApiTestSupport;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

import java.time.Duration;
import java.util.Arrays;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** R05: invio delle prove, verifica AUTO e REVIEW, esiti e punteggio. */
class ProofIntegrationTest extends ApiTestSupport {

    private static final byte[] PNG_BYTES = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0, 0, 0, 13, 'I', 'H', 'D', 'R'};

    /** Missione con: [0] AUTO obbligatorio 10 punti (risposta "Vesuvio"), [1] REVIEW obbligatorio 20, [2] REVIEW facoltativo 5. */
    private record Setup(Account author, Account player, long missionId, long participationId,
                         long autoId, long photoId, long bonusId) {
    }

    private Setup setup(String mode, Integer minutes) throws Exception {
        Account author = register();
        Account player = register();
        String duration = minutes == null ? "" : "\"durationMinutes\":" + minutes + ",";
        long missionId = idOf(mvc.perform(post("/api/missions").cookie(author.session())
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"title":"Missione con prove","summary":"Presentazione della missione.",
                                 "category":"PHOTOGRAPHY","mode":"%s",%s
                                 "objectives":[
                                   {"title":"Il vulcano","points":10,"mandatory":true,"verificationType":"AUTO","expectedAnswer":"Vesuvio"},
                                   {"title":"Foto del golfo","points":20,"mandatory":true,"verificationType":"REVIEW"},
                                   {"title":"Bonus","points":5,"mandatory":false,"verificationType":"REVIEW"}]}"""
                                .formatted(mode, duration)))
                .andExpect(status().isCreated()).andReturn());
        mvc.perform(post("/api/missions/{id}/publish", missionId).cookie(author.session())).andExpect(status().isOk());
        MvcResult accepted = mvc.perform(post("/api/missions/{id}/participations", missionId).cookie(player.session()))
                .andExpect(status().isCreated()).andReturn();
        String json = accepted.getResponse().getContentAsString();
        return new Setup(author, player, missionId, idOf(accepted),
                ((Number) JsonPath.read(json, "$.objectives[0].id")).longValue(),
                ((Number) JsonPath.read(json, "$.objectives[1].id")).longValue(),
                ((Number) JsonPath.read(json, "$.objectives[2].id")).longValue());
    }

    private MockMultipartHttpServletRequestBuilder proof(Setup s, long objectiveId, Cookie who) {
        var request = multipart("/api/participations/{id}/objectives/{o}/proof", s.participationId(), objectiveId);
        request.cookie(who);
        return request;
    }

    private static MockMultipartFile png() {
        return new MockMultipartFile("image", "golfo.png", "image/png", PNG_BYTES);
    }

    @Test
    void autoAnswerIsCheckedByTheServerAndCanBeRetried() throws Exception {
        Setup s = setup("ORDINARY", null);

        mvc.perform(proof(s, s.autoId(), s.player().session()).param("text", "Etna"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.objectives[0].progress.status").value("REJECTED"));
        mvc.perform(proof(s, s.autoId(), s.player().session()).param("text", "  vesuvio "))
                .andExpect(jsonPath("$.objectives[0].progress.status").value("VERIFIED"))
                .andExpect(jsonPath("$.objectives[0].progress.attempts").value(2));
        mvc.perform(proof(s, s.autoId(), s.player().session()).param("text", "vesuvio"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("OBJECTIVE_ALREADY_VERIFIED"));
    }

    @Test
    void reviewFlowWithImageCompletesTheMissionWithTheRightScore() throws Exception {
        Setup s = setup("ORDINARY", null);
        mvc.perform(proof(s, s.autoId(), s.player().session()).param("text", "Vesuvio")).andExpect(status().isOk());

        mvc.perform(proof(s, s.photoId(), s.player().session()).file(png()).param("text", "Dal lungomare"))
                .andExpect(jsonPath("$.objectives[1].progress.status").value("PENDING_REVIEW"))
                .andExpect(jsonPath("$.objectives[1].progress.hasImage").value(true));

        // L'autore vede la prova nella coda di revisione e puo' aprire l'immagine; un estraneo no.
        mvc.perform(get("/api/me/reviews").cookie(s.author().session()))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].objectiveTitle").value("Foto del golfo"))
                .andExpect(jsonPath("$[0].proofText").value("Dal lungomare"));
        mvc.perform(get("/api/participations/{id}/objectives/{o}/image", s.participationId(), s.photoId())
                        .cookie(s.author().session()))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(content().bytes(PNG_BYTES));
        mvc.perform(get("/api/participations/{id}/objectives/{o}/image", s.participationId(), s.photoId())
                        .cookie(register().session()))
                .andExpect(status().isForbidden());

        // Solo l'autore revisiona; dopo l'approvazione gli obbligatori sono completi ma resta il bonus.
        mvc.perform(post("/api/participations/{id}/objectives/{o}/review", s.participationId(), s.photoId())
                        .cookie(s.player().session()).contentType(MediaType.APPLICATION_JSON).content("{\"approved\":true}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/participations/{id}/objectives/{o}/review", s.participationId(), s.photoId())
                        .cookie(s.author().session()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"approved\":true,\"note\":\"Bella foto\"}"))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.objectives[1].progress.reviewNote").value("Bella foto"));

        mvc.perform(post("/api/participations/{id}/complete", s.participationId()).cookie(s.player().session()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.score").value(30));
        mvc.perform(get("/api/me/reviews").cookie(s.author().session())).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void closedParticipationsLeaveTheReviewQueue() throws Exception {
        // Completata con il bonus facoltativo ancora in revisione: il bonus non si puo' piu' revisionare.
        Setup completed = setup("ORDINARY", null);
        mvc.perform(proof(completed, completed.autoId(), completed.player().session()).param("text", "Vesuvio"));
        mvc.perform(proof(completed, completed.photoId(), completed.player().session()).param("text", "Foto"));
        mvc.perform(proof(completed, completed.bonusId(), completed.player().session()).param("text", "Bonus"));
        mvc.perform(post("/api/participations/{id}/objectives/{o}/review", completed.participationId(), completed.photoId())
                .cookie(completed.author().session()).contentType(MediaType.APPLICATION_JSON).content("{\"approved\":true}"));
        mvc.perform(post("/api/participations/{id}/complete", completed.participationId())
                        .cookie(completed.player().session()))
                .andExpect(jsonPath("$.status").value("COMPLETED"));
        mvc.perform(get("/api/me/reviews").cookie(completed.author().session()))
                .andExpect(jsonPath("$.length()").value(0));

        // Abbandonata con una prova in revisione.
        Setup abandoned = setup("ORDINARY", null);
        mvc.perform(proof(abandoned, abandoned.photoId(), abandoned.player().session()).param("text", "Foto"));
        mvc.perform(post("/api/participations/{id}/abandon", abandoned.participationId())
                        .cookie(abandoned.player().session()))
                .andExpect(jsonPath("$.status").value("ABANDONED"));
        mvc.perform(get("/api/me/reviews").cookie(abandoned.author().session()))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void rejectedProofCanBeResubmittedAndCompletionNeedsMandatoryObjectives() throws Exception {
        Setup s = setup("ORDINARY", null);
        mvc.perform(proof(s, s.photoId(), s.player().session()).param("text", "Una foto"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/participations/{id}/objectives/{o}/review", s.participationId(), s.photoId())
                        .cookie(s.author().session()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"approved\":false,\"note\":\"Non si vede il golfo\"}"))
                .andExpect(jsonPath("$.objectives[1].progress.status").value("REJECTED"));

        mvc.perform(post("/api/participations/{id}/complete", s.participationId()).cookie(s.player().session()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MANDATORY_OBJECTIVES_MISSING"));
        mvc.perform(proof(s, s.photoId(), s.player().session()).file(png()))
                .andExpect(jsonPath("$.objectives[1].progress.status").value("PENDING_REVIEW"))
                .andExpect(jsonPath("$.objectives[1].progress.attempts").value(2));
    }

    @Test
    void invalidProofsAreRejected() throws Exception {
        Setup s = setup("ORDINARY", null);
        MockMultipartFile disguised = new MockMultipartFile("image", "foto.png", "image/png",
                "<html>not an image</html>".getBytes());
        byte[] big = Arrays.copyOf(PNG_BYTES, 5 * 1024 * 1024 + 1);

        mvc.perform(proof(s, s.photoId(), s.player().session()).file(disguised))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_IMAGE"));
        mvc.perform(proof(s, s.photoId(), s.player().session())
                        .file(new MockMultipartFile("image", "big.png", "image/png", big)))
                .andExpect(status().isPayloadTooLarge())
                .andExpect(jsonPath("$.code").value("FILE_TOO_LARGE"));
        mvc.perform(proof(s, s.photoId(), s.player().session()))
                .andExpect(status().isBadRequest());
        mvc.perform(proof(s, s.autoId(), s.player().session()).file(png()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ANSWER_REQUIRED"));
        mvc.perform(proof(s, s.autoId(), s.author().session()).param("text", "Vesuvio"))
                .andExpect(status().isForbidden());
        mvc.perform(proof(s, 999_999, s.player().session()).param("text", "x"))
                .andExpect(status().isNotFound());
    }

    @Test
    void proofAfterTheDeadlineIsRefusedAndTheExpiryIsSaved() throws Exception {
        Setup s = setup("TIMED_SECRET", 20);
        clock.advance(Duration.ofMinutes(20));

        mvc.perform(proof(s, s.autoId(), s.player().session()).param("text", "Vesuvio"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DEADLINE_PASSED"));
        mvc.perform(get("/api/participations/{id}", s.participationId()).cookie(s.player().session()))
                .andExpect(jsonPath("$.status").value("EXPIRED"))
                .andExpect(jsonPath("$.score").value(0));
    }

    @Test
    void mandatoryProofSentInTimeIsJudgedAfterTheDeadline() throws Exception {
        Setup s = setup("TIMED_SECRET", 20);
        mvc.perform(proof(s, s.autoId(), s.player().session()).param("text", "Vesuvio")).andExpect(status().isOk());
        mvc.perform(proof(s, s.photoId(), s.player().session()).file(png())).andExpect(status().isOk());

        clock.advance(Duration.ofMinutes(25));
        mvc.perform(get("/api/participations/{id}", s.participationId()).cookie(s.player().session()))
                .andExpect(jsonPath("$.status").value("AWAITING_REVIEW"))
                .andExpect(jsonPath("$.acceptsProofs").value(false));

        mvc.perform(post("/api/participations/{id}/objectives/{o}/review", s.participationId(), s.photoId())
                        .cookie(s.author().session()).contentType(MediaType.APPLICATION_JSON).content("{\"approved\":true}"))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.score").value(30));
    }

    /** "Concludi" o "Abbandona" premuti un attimo dopo la scadenza: si vede l'esito deciso dal server, non un errore. */
    @Test
    void closingAfterTheDeadlineReturnsTheOutcomeAlreadyDecided() throws Exception {
        Setup s = setup("TIMED_SECRET", 10);
        mvc.perform(proof(s, s.autoId(), s.player().session()).param("text", "Vesuvio")).andExpect(status().isOk());
        mvc.perform(proof(s, s.photoId(), s.player().session()).file(png())).andExpect(status().isOk());
        mvc.perform(post("/api/participations/{id}/objectives/{o}/review", s.participationId(), s.photoId())
                .cookie(s.author().session()).contentType(MediaType.APPLICATION_JSON).content("{\"approved\":true}"))
                .andExpect(status().isOk());
        clock.advance(Duration.ofMinutes(11));

        // La prima richiesta applica la scadenza, le altre la trovano gia' applicata.
        for (String action : new String[]{"complete", "complete", "abandon"}) {
            mvc.perform(post("/api/participations/{id}/" + action, s.participationId()).cookie(s.player().session()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("COMPLETED"))
                    .andExpect(jsonPath("$.score").value(30));
        }
    }
}
