package it.unina.sidequest.mission.api;

import it.unina.sidequest.auth.security.SessionUser;
import it.unina.sidequest.mission.api.MissionAuthoringDtos.AuthorMissionSummary;
import it.unina.sidequest.mission.api.MissionAuthoringDtos.AuthorMissionView;
import it.unina.sidequest.mission.api.MissionAuthoringDtos.MissionRequest;
import it.unina.sidequest.mission.service.MissionAuthoringService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Gestione delle missioni da parte dell'autore (R02). Tutte le operazioni richiedono
 * autenticazione; l'ownership si controlla nel service.
 */
@RestController
@Tag(name = "Missioni - autore", description = "Creazione, modifica, pubblicazione e archiviazione")
public class MissionAuthoringController {

    private final MissionAuthoringService service;

    public MissionAuthoringController(MissionAuthoringService service) {
        this.service = service;
    }

    @PostMapping("/api/missions")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crea una missione in bozza")
    public AuthorMissionView create(@AuthenticationPrincipal SessionUser actor,
                                    @Valid @RequestBody MissionRequest request) {
        return service.create(actor, request);
    }

    @PutMapping("/api/missions/{id}")
    @Operation(summary = "Modifica una missione (solo se nessuno l'ha ancora accettata)")
    public AuthorMissionView update(@AuthenticationPrincipal SessionUser actor, @PathVariable Long id,
                                    @Valid @RequestBody MissionRequest request) {
        return service.update(actor, id, request);
    }

    @PostMapping("/api/missions/{id}/publish")
    @Operation(summary = "Pubblica una bozza")
    public AuthorMissionView publish(@AuthenticationPrincipal SessionUser actor, @PathVariable Long id) {
        return service.publish(actor, id);
    }

    @PostMapping("/api/missions/{id}/archive")
    @Operation(summary = "Archivia una missione (autore o admin)")
    public AuthorMissionSummary archive(@AuthenticationPrincipal SessionUser actor, @PathVariable Long id) {
        return service.archive(actor, id);
    }

    @GetMapping("/api/missions/{id}/manage")
    @Operation(summary = "Vista completa per l'autore, con le risposte attese")
    public AuthorMissionView manage(@AuthenticationPrincipal SessionUser actor, @PathVariable Long id) {
        return service.manage(actor, id);
    }

    @GetMapping("/api/me/missions")
    @Operation(summary = "Le missioni che ho creato")
    public List<AuthorMissionSummary> mine(@AuthenticationPrincipal SessionUser actor) {
        return service.mine(actor);
    }
}
