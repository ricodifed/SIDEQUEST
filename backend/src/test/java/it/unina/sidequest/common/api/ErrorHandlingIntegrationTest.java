package it.unina.sidequest.common.api;

import it.unina.sidequest.support.ApiTestSupport;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Ogni errore, anche quelli generati da Spring prima dei controller, risponde con un
 * Problem Details con stato corretto e codice stabile: mai un 500 per un errore del client.
 */
class ErrorHandlingIntegrationTest extends ApiTestSupport {

    @Test
    void clientErrorsGetTheRightStatusAndAProblemBody() throws Exception {
        Cookie session = register().session();

        mvc.perform(post("/api/auth/login").contentType(MediaType.TEXT_PLAIN).content("x"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_MEDIA_TYPE"));
        mvc.perform(post("/api/participations/1/objectives/1/proof").cookie(session)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnsupportedMediaType());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
        mvc.perform(get("/api/missions").param("size", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        mvc.perform(get("/api/participations/abc").cookie(session))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/does-not-exist").cookie(session))
                .andExpect(status().isNotFound())
                .andExpect(header().string("Content-Type", containsString("application/problem+json")))
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
        mvc.perform(delete("/api/missions/1").cookie(session))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
    }

    @Test
    void unusableValuesAreInvalidInputNotConflicts() throws Exception {
        Cookie session = register().session();
        String mission = """
                {"title":"%s","summary":"Presentazione della missione.","category":%s,"mode":"ORDINARY",
                 "objectives":[{"title":"Foto","points":10,"mandatory":true,"verificationType":"REVIEW"}]}""";
        mvc.perform(post("/api/missions").cookie(session).contentType(MediaType.APPLICATION_JSON)
                        .content(mission.formatted("Con \\u0000 nullo", "\"PUZZLE\"")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
        mvc.perform(post("/api/missions").cookie(session).contentType(MediaType.APPLICATION_JSON)
                        .content(mission.formatted("Missione", "1")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    @Test
    void hugePageNumbersAreRefusedInsteadOfFailing() throws Exception {
        for (String url : new String[]{"/api/missions", "/api/paths"}) {
            mvc.perform(get(url).param("page", "2147483647").param("size", "50"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        }
    }

    @Test
    void inputProblemsAreExplainedInItalian() throws Exception {
        String mission = """
                {"title":"%s","summary":"Presentazione della missione.","category":"PUZZLE","mode":"ORDINARY",
                 "objectives":[{"title":"Foto","points":%s,"mandatory":true,"verificationType":"REVIEW"}]}""";
        Cookie session = register().session();

        mvc.perform(post("/api/missions").cookie(session).contentType(MediaType.APPLICATION_JSON)
                        .content(mission.formatted("a    ", "10")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Titolo: da 3 a 100 caratteri"));
        mvc.perform(post("/api/missions").cookie(session).contentType(MediaType.APPLICATION_JSON)
                        .content(mission.formatted("Missione", "10.7")))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                        {"email":"accenti@test.it","nickname":"accenti","password":"%s1a"}""".formatted("\u00e8".repeat(40))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PASSWORD_TOO_LONG"));
        // Anche con un browser in inglese.
        mvc.perform(post("/api/missions").cookie(session).header("Accept-Language", "en-US")
                        .contentType(MediaType.APPLICATION_JSON).content(mission.formatted("   ", "5000")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").value("Campo obbligatorio"))
                .andExpect(jsonPath("$.errors['objectives[0].points']").value(containsString("1000")))
                .andExpect(jsonPath("$.errors['objectives[0].points']").value(containsString("deve")));
    }
}
