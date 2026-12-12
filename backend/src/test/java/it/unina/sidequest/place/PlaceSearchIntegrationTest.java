package it.unina.sidequest.place;

import it.unina.sidequest.support.ApiTestSupport;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Controlli dell'endpoint che non arrivano a Nominatim: autenticazione e validazione del testo cercato. */
class PlaceSearchIntegrationTest extends ApiTestSupport {

    @Test
    void anonymousUsersCannotSearchPlaces() throws Exception {
        mvc.perform(get("/api/places/search").param("q", "Via Toledo")).andExpect(status().isUnauthorized());
    }

    @Test
    void aTooShortQueryIsRejectedBeforeAnyExternalCall() throws Exception {
        mvc.perform(get("/api/places/search").param("q", "ab").cookie(register().session()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").exists());
    }
}
