package it.unina.sidequest.participation.api;

import it.unina.sidequest.auth.security.SessionUser;
import it.unina.sidequest.participation.api.ParticipationDtos.MissionParticipant;
import it.unina.sidequest.participation.api.ParticipationDtos.ParticipationSummary;
import it.unina.sidequest.participation.api.ParticipationDtos.ParticipationView;
import it.unina.sidequest.participation.service.ParticipationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Accettazione e consultazione delle partecipazioni (R04). Nessun endpoint accetta
 * istanti o durate dal client: il corpo delle richieste e' vuoto.
 */
@RestController
@Tag(name = "Partecipazioni", description = "Accettazione, timer e stato delle partecipazioni")
public class ParticipationController {

    private final ParticipationService service;

    public ParticipationController(ParticipationService service) {
        this.service = service;
    }

    @PostMapping("/api/missions/{missionId}/participations")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Accetta una missione (per le segrete avvia il conto alla rovescia)")
    public ParticipationView accept(@AuthenticationPrincipal SessionUser actor, @PathVariable Long missionId) {
        return service.accept(actor, missionId);
    }

    @GetMapping("/api/participations/{id}")
    @Operation(summary = "Stato, obiettivi e tempo residuo calcolato dal server")
    public ParticipationView get(@AuthenticationPrincipal SessionUser actor, @PathVariable Long id) {
        return service.get(actor, id);
    }

    @PostMapping("/api/participations/{id}/abandon")
    @Operation(summary = "Abbandona la missione")
    public ParticipationView abandon(@AuthenticationPrincipal SessionUser actor, @PathVariable Long id) {
        return service.abandon(actor, id);
    }

    @GetMapping("/api/missions/{missionId}/participations")
    @Operation(summary = "Partecipanti di una missione con stato e punteggio (solo per l'autore)")
    public List<MissionParticipant> participants(@AuthenticationPrincipal SessionUser actor, @PathVariable Long missionId) {
        return service.ofMission(actor, missionId);
    }

    @GetMapping("/api/me/participations")
    @Operation(summary = "Le missioni a cui partecipo o ho partecipato")
    public List<ParticipationSummary> mine(@AuthenticationPrincipal SessionUser actor) {
        return service.mine(actor);
    }
}
