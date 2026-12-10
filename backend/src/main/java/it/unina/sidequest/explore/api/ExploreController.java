package it.unina.sidequest.explore.api;

import it.unina.sidequest.auth.security.SessionUser;
import it.unina.sidequest.common.api.PageResponse;
import it.unina.sidequest.explore.api.ExploreDtos.MapPoint;
import it.unina.sidequest.explore.api.ExploreDtos.MissionCard;
import it.unina.sidequest.explore.api.ExploreDtos.MissionDetail;
import it.unina.sidequest.explore.service.ExploreService;
import it.unina.sidequest.explore.service.ExploreService.Filters;
import it.unina.sidequest.mission.domain.MissionCategory;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Catalogo pubblico (R03): accessibile anche senza login. Con la sessione, ogni missione
 * riporta la situazione dell'utente e si puo' filtrare per quelle che puo' accettare.
 */
@RestController
@Validated
@RequestMapping("/api/missions")
@Tag(name = "Esplorazione", description = "Catalogo pubblico: elenco, mappa e dettaglio")
public class ExploreController {

    private final ExploreService service;

    public ExploreController(ExploreService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Missioni pubblicate, con ricerca e filtri")
    public PageResponse<MissionCard> list(
            @AuthenticationPrincipal SessionUser viewer,
            @Parameter(description = "Parola chiave in titolo, presentazione o luogo")
            @RequestParam(required = false) @Size(max = 100) String q,
            @RequestParam(required = false) MissionCategory category,
            @Parameter(description = "Solo le missioni che l'utente autenticato puo' accettare")
            @RequestParam(defaultValue = "false") boolean available,
            @RequestParam(defaultValue = "0") @Min(0) @Max(PageResponse.MAX_PAGE) int page,
            @RequestParam(defaultValue = "12") @Min(1) @Max(50) int size) {
        return service.search(viewer, new Filters(q, category, available), PageRequest.of(page, size));
    }

    @GetMapping("/map")
    @Operation(summary = "Missioni georeferenziate per la mappa (stessi filtri dell'elenco)")
    public List<MapPoint> map(
            @AuthenticationPrincipal SessionUser viewer,
            @RequestParam(required = false) @Size(max = 100) String q,
            @RequestParam(required = false) MissionCategory category,
            @RequestParam(defaultValue = "false") boolean available) {
        return service.mapPoints(viewer, new Filters(q, category, available));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Dettaglio pubblico. Per le missioni segrete non contiene gli obiettivi")
    public MissionDetail detail(@AuthenticationPrincipal SessionUser viewer, @PathVariable Long id) {
        return service.detail(viewer, id);
    }
}
