package it.unina.sidequest.participation.api;

import it.unina.sidequest.support.ApiTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** L'autore vede chi ha accettato la sua missione, con esito e punteggio; nessun altro puo' farlo. */
class MissionParticipantsIntegrationTest extends ApiTestSupport {

    @Test
    void theAuthorSeesParticipantsWithStatusAndScoreOthersCannot() throws Exception {
        Account author = register();
        Account player = register();
        Account stranger = register();
        long missionId = idOf(mvc.perform(post("/api/missions").cookie(author.session()).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Indovinello del faro","summary":"Un enigma breve sul faro del porto.",
                                 "category":"PUZZLE","mode":"ORDINARY",
                                 "objectives":[{"title":"La luce","points":5,"mandatory":true,
                                 "verificationType":"AUTO","expectedAnswer":"lanterna"}]}"""))
                .andExpect(status().isCreated()).andReturn());
        mvc.perform(post("/api/missions/{id}/publish", missionId).cookie(author.session())).andExpect(status().isOk());

        String accepted = mvc.perform(post("/api/missions/{id}/participations", missionId).cookie(player.session()))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long participationId = ((Number) com.jayway.jsonpath.JsonPath.read(accepted, "$.id")).longValue();
        long objectiveId = ((Number) com.jayway.jsonpath.JsonPath.read(accepted, "$.objectives[0].id")).longValue();
        mvc.perform(multipart("/api/participations/{p}/objectives/{o}/proof", participationId, objectiveId)
                        .param("text", "Lanterna").cookie(player.session()))
                .andExpect(status().isOk());

        mvc.perform(get("/api/missions/{id}/participations", missionId).cookie(author.session()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(participationId))
                .andExpect(jsonPath("$[0].participantNickname").value(player.nickname()))
                .andExpect(jsonPath("$[0].status").value("COMPLETED"))
                .andExpect(jsonPath("$[0].score").value(5))
                .andExpect(jsonPath("$[0].maxScore").value(5));

        mvc.perform(get("/api/missions/{id}/participations", missionId).cookie(player.session()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/missions/{id}/participations", missionId).cookie(stranger.session()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/missions/{id}/participations", missionId)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/missions/{id}/participations", 999_999).cookie(author.session()))
                .andExpect(status().isNotFound());
    }
}
