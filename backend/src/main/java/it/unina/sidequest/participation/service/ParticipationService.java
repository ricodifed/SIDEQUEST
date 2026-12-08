package it.unina.sidequest.participation.service;

import it.unina.sidequest.auth.security.SessionUser;
import it.unina.sidequest.common.api.ApiException;
import it.unina.sidequest.mission.domain.Mission;
import it.unina.sidequest.mission.repository.MissionRepository;
import it.unina.sidequest.participation.api.ParticipationDtos.ParticipationSummary;
import it.unina.sidequest.participation.api.ParticipationDtos.ParticipationView;
import it.unina.sidequest.participation.domain.AcceptancePolicy;
import it.unina.sidequest.participation.domain.Participation;
import it.unina.sidequest.participation.domain.ParticipationStatus;
import it.unina.sidequest.participation.repository.ParticipationRepository;
import it.unina.sidequest.user.domain.User;
import it.unina.sidequest.user.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/**
 * Casi d'uso del partecipante (R04). L'istante corrente viene sempre dal {@link Clock}
 * del server: nessun parametro della richiesta influisce su accettazione o scadenza.
 */
@Service
public class ParticipationService {

    private final ParticipationRepository participations;
    private final MissionRepository missions;
    private final UserRepository users;
    private final Clock clock;

    public ParticipationService(ParticipationRepository participations, MissionRepository missions,
                                UserRepository users, Clock clock) {
        this.participations = participations;
        this.missions = missions;
        this.users = users;
        this.clock = clock;
    }

    /**
     * Accetta una missione: per le segrete il conto alla rovescia parte adesso.
     * L'indice unico sulle partecipazioni attive copre il caso di due richieste simultanee.
     */
    @Transactional
    public ParticipationView accept(SessionUser actor, Long missionId) {
        Mission mission = missions.findById(missionId).orElseThrow(() -> ApiException.notFound("Missione"));
        User participant = users.findById(actor.id()).orElseThrow(() -> ApiException.notFound("Utente"));
        List<ParticipationStatus> previous = participations.findStatusesByMissionAndParticipant(missionId, actor.id());
        Instant now = clock.instant();
        Participation participation = Participation.accept(mission, participant, previous, now);
        try {
            participations.saveAndFlush(participation);
        } catch (DataIntegrityViolationException e) {
            throw ApiException.conflict(AcceptancePolicy.ALREADY_ACTIVE, "Stai gia' partecipando a questa missione");
        }
        return ParticipationView.of(participation, now);
    }

    /**
     * Lettura con controllo della scadenza: se il tempo e' finito lo stato viene aggiornato
     * e salvato prima di rispondere (per questo la transazione non e' di sola lettura).
     */
    @Transactional
    public ParticipationView get(SessionUser actor, Long participationId) {
        Participation participation = loadVisible(actor, participationId);
        Instant now = clock.instant();
        participation.applyDeadline(now);
        return ParticipationView.of(participation, now);
    }

    @Transactional
    public ParticipationView abandon(SessionUser actor, Long participationId) {
        Participation participation = loadOwned(actor, participationId);
        Instant now = clock.instant();
        if (participation.applyDeadline(now)) {
            // Il tempo era gia' scaduto: l'esito e' quello della scadenza, non l'abbandono.
            return ParticipationView.of(participation, now);
        }
        participation.abandon(now);
        return ParticipationView.of(participation, now);
    }

    @Transactional
    public List<ParticipationSummary> mine(SessionUser actor) {
        Instant now = clock.instant();
        List<Participation> list = participations.findByParticipantIdOrderByAcceptedAtDesc(actor.id());
        list.forEach(p -> p.applyDeadline(now));
        return list.stream().map(p -> ParticipationSummary.of(p, now)).toList();
    }

    /** Il partecipante e l'autore della missione (che dovra' revisionare le prove). */
    private Participation loadVisible(SessionUser actor, Long participationId) {
        Participation participation = load(participationId);
        if (!participation.isOwnedBy(actor.id()) && !participation.getMission().isAuthoredBy(actor.id())) {
            throw ApiException.forbidden("Non puoi vedere questa partecipazione");
        }
        return participation;
    }

    private Participation loadOwned(SessionUser actor, Long participationId) {
        Participation participation = load(participationId);
        if (!participation.isOwnedBy(actor.id())) {
            throw ApiException.forbidden("Solo il partecipante puo' farlo");
        }
        return participation;
    }

    private Participation load(Long participationId) {
        return participations.findById(participationId)
                .orElseThrow(() -> ApiException.notFound("Partecipazione"));
    }
}
