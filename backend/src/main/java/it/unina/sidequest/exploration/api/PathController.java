package it.unina.sidequest.exploration.api;

import it.unina.sidequest.auth.security.SessionUser;
import it.unina.sidequest.common.api.PageResponse;
import it.unina.sidequest.exploration.api.ExplorationDtos.PathDetail;
import it.unina.sidequest.exploration.api.ExplorationDtos.PathRequest;
import it.unina.sidequest.exploration.api.ExplorationDtos.PathSummary;
import it.unina.sidequest.exploration.service.PathService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Percorsi di missioni (R19): elenco e dettaglio pubblici, composizione per gli utenti autenticati. */
@RestController
@Validated
@Tag(name = "Percorsi (R19)", description = "Sequenze ordinate di missioni con progresso e sblocco delle tappe")
public class PathController {

    private final PathService service;

    public PathController(PathService service) {
        this.service = service;
    }

    @GetMapping("/api/paths")
    @Operation(summary = "Percorsi pubblicati")
    public PageResponse<PathSummary> list(@RequestParam(defaultValue = "0") @Min(0) @Max(PageResponse.MAX_PAGE) int page,
                                          @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size) {
        return service.published(PageRequest.of(page, size));
    }

    @GetMapping("/api/paths/{id}")
    @Operation(summary = "Dettaglio con tappe, progresso di chi guarda e tappe sbloccate")
    public PathDetail get(@AuthenticationPrincipal SessionUser viewer, @PathVariable Long id) {
        return service.get(viewer, id);
    }

    @PostMapping("/api/paths")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crea un percorso in bozza con 2-10 missioni pubblicate, in ordine")
    public PathDetail create(@AuthenticationPrincipal SessionUser actor, @Valid @RequestBody PathRequest request) {
        return service.create(actor, request);
    }

    @PutMapping("/api/paths/{id}")
    @Operation(summary = "Modifica un percorso in bozza")
    public PathDetail update(@AuthenticationPrincipal SessionUser actor, @PathVariable Long id,
                             @Valid @RequestBody PathRequest request) {
        return service.update(actor, id, request);
    }

    @PostMapping("/api/paths/{id}/publish")
    @Operation(summary = "Pubblica il percorso")
    public PathDetail publish(@AuthenticationPrincipal SessionUser actor, @PathVariable Long id) {
        return service.publish(actor, id);
    }

    @PostMapping("/api/paths/{id}/archive")
    @Operation(summary = "Archivia il percorso (autore o admin)")
    public PathDetail archive(@AuthenticationPrincipal SessionUser actor, @PathVariable Long id) {
        return service.archive(actor, id);
    }

    @GetMapping("/api/me/paths")
    @Operation(summary = "I percorsi che ho creato")
    public List<PathSummary> mine(@AuthenticationPrincipal SessionUser actor) {
        return service.mine(actor);
    }
}
