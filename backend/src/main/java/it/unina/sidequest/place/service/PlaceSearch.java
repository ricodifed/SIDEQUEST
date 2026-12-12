package it.unina.sidequest.place.service;

import com.fasterxml.jackson.annotation.JsonProperty;
import it.unina.sidequest.common.api.ApiException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Cerca un indirizzo o un luogo con Nominatim (geocodifica di OpenStreetMap), per posizionare una missione senza
 * cercarla a mano sulla mappa.
 *
 * <p>La chiamata passa dal server e non dal browser: la Content Security Policy del front-end ammette richieste solo
 * verso la propria origine, e il server rispetta la policy d'uso di Nominatim
 * (https://operations.osmfoundation.org/policies/nominatim/): User-Agent che identifica l'applicazione, al massimo
 * una richiesta al secondo, risultati gia' ottenuti tenuti in memoria, nessuna ricerca mentre si scrive (il client
 * cerca solo quando l'utente lo chiede).
 */
@Service
public class PlaceSearch {

    /** Risultato pronto per l'interfaccia: nome breve per il campo "Nome del luogo" e indirizzo completo. */
    public record Place(String name, String label, double latitude, double longitude) {
    }

    record NominatimPlace(@JsonProperty("display_name") String displayName, String name, String lat, String lon,
                          Map<String, String> address) {
    }

    static final int MAX_RESULTS = 5;
    private static final int CACHE_SIZE = 500;
    /** Stesso limite del campo placeName della missione. */
    private static final int MAX_NAME_LENGTH = 120;

    private final RestClient client;
    private final long minIntervalNanos;
    private long lastCallNanos;
    private final Map<String, List<Place>> cache = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, List<Place>> eldest) {
            return size() > CACHE_SIZE;
        }
    };

    @Autowired
    public PlaceSearch(RestClient.Builder builder,
                       @Value("${sidequest.geocoding.url}") String url,
                       @Value("${sidequest.geocoding.user-agent}") String userAgent) {
        this(builder, url, userAgent, Duration.ofSeconds(1));
    }

    PlaceSearch(RestClient.Builder builder, String url, String userAgent, Duration minInterval) {
        this.client = builder.baseUrl(url).defaultHeader(HttpHeaders.USER_AGENT, userAgent).build();
        this.minIntervalNanos = minInterval.toNanos();
        this.lastCallNanos = System.nanoTime() - minIntervalNanos;
    }

    /**
     * Fino a {@value #MAX_RESULTS} luoghi per il testo cercato. Le richieste sono una alla volta e distanziate di
     * almeno un secondo: con piu' utenti insieme si aspetta un po', ma Nominatim non viene mai sovraccaricato.
     */
    public synchronized List<Place> search(String query) {
        String key = query.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ITALIAN);
        List<Place> cached = cache.get(key);
        if (cached != null) {
            return cached;
        }
        waitForTurn();
        try {
            NominatimPlace[] found = client.get()
                    .uri(uri -> uri.path("/search")
                            .queryParam("q", key)
                            .queryParam("format", "jsonv2")
                            .queryParam("limit", MAX_RESULTS)
                            .queryParam("addressdetails", 1)
                            .queryParam("accept-language", "it")
                            .build())
                    .retrieve()
                    .body(NominatimPlace[].class);
            List<Place> places = found == null ? List.of() : Arrays.stream(found).map(PlaceSearch::toPlace).toList();
            cache.put(key, places);
            return places;
        } catch (RestClientException | IllegalArgumentException e) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "PLACE_SEARCH_UNAVAILABLE",
                    "La ricerca dei luoghi non e' disponibile in questo momento: scegli il punto con un clic sulla mappa.");
        } finally {
            lastCallNanos = System.nanoTime();
        }
    }

    private void waitForTurn() {
        long wait = lastCallNanos + minIntervalNanos - System.nanoTime();
        if (wait <= 0) {
            return;
        }
        try {
            Thread.sleep(Duration.ofNanos(wait));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "PLACE_SEARCH_UNAVAILABLE",
                    "Ricerca interrotta: riprova.");
        }
    }

    /**
     * Nome breve per il campo "Nome del luogo": il luogo (o la via con il civico) e il comune, per esempio
     * "Via Toledo 256, Napoli". Senza questi dati si usano le prime tre parti dell'indirizzo completo.
     */
    private static Place toPlace(NominatimPlace p) {
        Map<String, String> address = p.address() == null ? Map.of() : p.address();
        String street = address.get("road") == null ? null
                : address.get("road") + (address.get("house_number") == null ? "" : " " + address.get("house_number"));
        String what = p.name() != null && !p.name().isBlank() ? p.name() : street;
        String where = Stream.of("city", "town", "village", "municipality", "county")
                .map(address::get).filter(v -> v != null && !v.isBlank()).findFirst().orElse(null);
        String name = Stream.of(what, where).filter(v -> v != null && !v.isBlank()).distinct()
                .collect(Collectors.joining(", "));
        if (what == null) {
            name = Arrays.stream(p.displayName().split(",")).map(String::trim).limit(3)
                    .collect(Collectors.joining(", "));
        }
        if (name.length() > MAX_NAME_LENGTH) {
            name = name.substring(0, MAX_NAME_LENGTH).trim();
        }
        return new Place(name, p.displayName(), Double.parseDouble(p.lat()), Double.parseDouble(p.lon()));
    }
}
