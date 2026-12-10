package it.unina.sidequest.participation.service;

import it.unina.sidequest.auth.security.SessionUser;
import it.unina.sidequest.common.api.ApiException;
import it.unina.sidequest.mission.domain.Objective;
import it.unina.sidequest.participation.domain.Participation;
import it.unina.sidequest.participation.repository.ParticipationRepository;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Controlli di ownership sulle partecipazioni, in un solo punto:
 * il partecipante agisce sulla propria, l'autore della missione revisiona, entrambi leggono.
 * Chi carica per modificare ({@link #ownedBy}, {@link #reviewableBy}) blocca anche la riga.
 */
@Component
public class ParticipationAccess {

    private final ParticipationRepository participations;

    public ParticipationAccess(ParticipationRepository participations) {
        this.participations = participations;
    }

    private static Participation require(Optional<Participation> found) {
        return found.orElseThrow(() -> ApiException.notFound("Partecipazione non trovata"));
    }

    /** Partecipante o autore della missione. */
    public Participation visibleTo(SessionUser actor, Long participationId) {
        Participation p = require(participations.findById(participationId));
        if (!p.isOwnedBy(actor.id()) && !p.getMission().isAuthoredBy(actor.id())) {
            throw ApiException.forbidden("Non puoi vedere questa partecipazione");
        }
        return p;
    }

    public Participation ownedBy(SessionUser actor, Long participationId) {
        Participation p = require(participations.findByIdForUpdate(participationId));
        if (!p.isOwnedBy(actor.id())) {
            throw ApiException.forbidden("Solo il partecipante puo' farlo");
        }
        return p;
    }

    public Participation reviewableBy(SessionUser actor, Long participationId) {
        Participation p = require(participations.findByIdForUpdate(participationId));
        if (!p.getMission().isAuthoredBy(actor.id())) {
            throw ApiException.forbidden("Solo l'autore della missione puo' revisionare le prove");
        }
        return p;
    }

    public static Objective objectiveOf(Participation p, Long objectiveId) {
        return p.getMission().getObjectives().stream()
                .filter(o -> o.getId().equals(objectiveId))
                .findFirst()
                .orElseThrow(() -> ApiException.notFound("Obiettivo non trovato"));
    }
}
