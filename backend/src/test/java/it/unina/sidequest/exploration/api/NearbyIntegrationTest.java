package it.unina.sidequest.exploration.api;

import com.jayway.jsonpath.JsonPath;
import it.unina.sidequest.support.ApiTestSupport;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * R20: missioni ordinate per distanza da un punto. Le missioni di prova stanno in mezzo
 * all'Atlantico, lontano dai dati demo e dagli altri test.
 */
class NearbyIntegrationTest extends ApiTestSupport {

    private static final double LAT = 10.0;
    private static final double LNG = -30.0;
    /** Gradi di latitudine per 1 km. */
    private static final double KM = 1 / 111.195;

    private long missionAt(Cookie author, String title, double lat, double lng, String mode) throws Exception {
        String duration = "TIMED_SECRET".equals(mode) ? "\"durationMinutes\":10," : "";
        long id = idOf(mvc.perform(post("/api/missions").cookie(author).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"%s","summary":"Missione in mezzo all'oceano.","category":"EXPLORATION",
                                 "mode":"%s",%s"location":{"latitude":%s,"longitude":%s},
                                 "objectives":[{"title":"Obiettivo riservato","points":5,"mandatory":true,
                                 "verificationType":"AUTO","expectedAnswer":"balena"}]}"""
                                .formatted(title, mode, duration, lat, lng)))
                .andExpect(status().isCreated()).andReturn());
        mvc.perform(post("/api/missions/{id}/publish", id).cookie(author)).andExpect(status().isOk());
        return id;
    }

    @Test
    void missionsWithinTheRadiusAreSortedByServerComputedDistance() throws Exception {
        Cookie author = register().session();
        long far = missionAt(author, "Lontana 8 km", LAT + 8 * KM, LNG, "ORDINARY");
        long near = missionAt(author, "Vicina 0,5 km", LAT + 0.5 * KM, LNG, "ORDINARY");
        long middle = missionAt(author, "Media 2 km", LAT - 2 * KM, LNG, "TIMED_SECRET");

        String json = mvc.perform(get("/api/missions/nearby").param("lat", "" + LAT).param("lng", "" + LNG))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.radiusKm").value(5.0))
                .andReturn().getResponse().getContentAsString();
        List<Integer> ids = JsonPath.read(json, "$.items[*].mission.id");
        List<Double> distances = JsonPath.read(json, "$.items[*].distanceKm");
        assertThat(ids).containsExactly((int) near, (int) middle);
        assertThat(distances.get(0)).isBetween(0.49, 0.51);
        assertThat(distances.get(1)).isBetween(1.99, 2.01);
        // Una missione segreta compare con la sola presentazione: nessun obiettivo.
        assertThat(json).doesNotContain("Obiettivo riservato", "balena", "expectedAnswer");

        String wide = mvc.perform(get("/api/missions/nearby").param("lat", "" + LAT).param("lng", "" + LNG)
                        .param("radiusKm", "10"))
                .andReturn().getResponse().getContentAsString();
        assertThat(JsonPath.<List<Integer>>read(wide, "$.items[*].mission.id"))
                .containsExactly((int) near, (int) middle, (int) far);
    }

    @Test
    void invalidCoordinatesAndRadiusAreRejected() throws Exception {
        mvc.perform(get("/api/missions/nearby").param("lat", "91").param("lng", "0"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/missions/nearby").param("lat", "0").param("lng", "-181"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/missions/nearby").param("lat", "0").param("lng", "0").param("radiusKm", "0"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/missions/nearby").param("lat", "0").param("lng", "0").param("radiusKm", "51"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/missions/nearby").param("lng", "0"))
                .andExpect(status().isBadRequest());
    }
}
