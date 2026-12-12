package it.unina.sidequest.place.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.unina.sidequest.place.service.PlaceSearch;
import it.unina.sidequest.place.service.PlaceSearch.Place;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Ricerca di un indirizzo per il luogo di una missione (R02). Solo per utenti autenticati, che creano missioni. */
@RestController
@Validated
@Tag(name = "Luoghi", description = "Ricerca di indirizzi con OpenStreetMap (Nominatim) per il luogo di una missione")
public class PlaceController {

    private final PlaceSearch search;

    public PlaceController(PlaceSearch search) {
        this.search = search;
    }

    @GetMapping("/api/places/search")
    @Operation(summary = "Fino a 5 luoghi che corrispondono al testo, con coordinate (dati OpenStreetMap, licenza ODbL)")
    public List<Place> search(@Parameter(description = "Indirizzo o nome del luogo, per esempio \"Via Toledo, Napoli\"")
                              @RequestParam @NotBlank @Size(min = 3, max = 200) String q) {
        return search.search(q);
    }
}
