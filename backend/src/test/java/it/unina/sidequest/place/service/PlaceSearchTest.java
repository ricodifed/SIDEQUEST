package it.unina.sidequest.place.service;

import it.unina.sidequest.common.api.ApiException;
import it.unina.sidequest.place.service.PlaceSearch.Place;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.hamcrest.Matchers.startsWith;

/** Ricerca dei luoghi contro un Nominatim simulato: nessuna richiesta esce davvero verso Internet. */
class PlaceSearchTest {

    private static final String TOLEDO = """
            [{"display_name":"256, Via Toledo, San Ferdinando, Napoli, Campania, 80132, Italia","name":"",
              "lat":"40.8423","lon":"14.2489","osm_id":1,
              "address":{"house_number":"256","road":"Via Toledo","suburb":"San Ferdinando","city":"Napoli"}}]""";

    private MockRestServiceServer server;
    private PlaceSearch search;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        search = new PlaceSearch(builder, "https://nominatim.test", "SideQuest-test", Duration.ZERO);
    }

    @Test
    void identifiesTheAppAndReturnsShortNameFullLabelAndCoordinates() {
        server.expect(requestTo(startsWith("https://nominatim.test/search")))
                .andExpect(queryParam("q", "via%20toledo%2C%20napoli"))
                .andExpect(queryParam("format", "jsonv2"))
                .andExpect(queryParam("addressdetails", "1"))
                .andExpect(header(HttpHeaders.USER_AGENT, "SideQuest-test"))
                .andRespond(withSuccess(TOLEDO, MediaType.APPLICATION_JSON));

        List<Place> places = search.search("  Via Toledo,   Napoli ");

        assertThat(places).containsExactly(new Place("Via Toledo 256, Napoli",
                "256, Via Toledo, San Ferdinando, Napoli, Campania, 80132, Italia", 40.8423, 14.2489));
        server.verify();
    }

    @Test
    void aNamedPlaceKeepsItsNameAndAPlaceWithoutDetailsUsesTheFirstPartsOfTheAddress() {
        server.expect(requestTo(startsWith("https://nominatim.test/search")))
                .andRespond(withSuccess("""
                        [{"display_name":"Castel dell'Ovo, Via Eldorado, San Ferdinando, Napoli, Italia",
                          "name":"Castel dell'Ovo","lat":"40.828","lon":"14.247","address":{"city":"Napoli"}},
                         {"display_name":"Golfo di Napoli, Campania, Italia","lat":"40.7","lon":"14.2"}]""",
                        MediaType.APPLICATION_JSON));

        assertThat(search.search("Castel dell'Ovo")).extracting(Place::name)
                .containsExactly("Castel dell'Ovo, Napoli", "Golfo di Napoli, Campania, Italia");
    }

    /** Le graffe sono testo da cercare, non segnaposto dell'URL. */
    @Test
    void curlyBracesAreSearchedAsPlainText() {
        server.expect(queryParam("q", "bar%20%7Broma%7D"))
                .andRespond(withSuccess(TOLEDO, MediaType.APPLICATION_JSON));

        assertThat(search.search("Bar {Roma}")).hasSize(1);
        server.verify();
    }

    @Test
    void theSameSearchIsAnsweredFromMemory() {
        server.expect(requestTo(startsWith("https://nominatim.test/search")))
                .andRespond(withSuccess(TOLEDO, MediaType.APPLICATION_JSON));

        List<Place> first = search.search("Via Toledo");
        List<Place> second = search.search("via toledo");

        assertThat(second).isEqualTo(first);
        server.verify();
    }

    @Test
    void anUnavailableServiceBecomesA503WithAnAlternative() {
        server.expect(requestTo(startsWith("https://nominatim.test/search"))).andRespond(withServerError());

        assertThatThrownBy(() -> search.search("Via Toledo"))
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
                    assertThat(e.getCode()).isEqualTo("PLACE_SEARCH_UNAVAILABLE");
                    assertThat(e.getMessage()).contains("clic sulla mappa");
                });
    }

    @Test
    void requestsAreSpacedByTheMinimumInterval() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer slowServer = MockRestServiceServer.bindTo(builder).build();
        PlaceSearch spaced = new PlaceSearch(builder, "https://nominatim.test", "SideQuest-test", Duration.ofMillis(300));
        slowServer.expect(requestTo(startsWith("https://nominatim.test/search"))).andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));
        slowServer.expect(requestTo(startsWith("https://nominatim.test/search"))).andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        spaced.search("Primo luogo");
        long start = System.nanoTime();
        spaced.search("Secondo luogo");

        assertThat(Duration.ofNanos(System.nanoTime() - start)).isGreaterThanOrEqualTo(Duration.ofMillis(250));
    }
}
