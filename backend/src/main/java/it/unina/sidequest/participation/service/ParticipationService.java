package it.unina.sidequest.participation.service;

import it.unina.sidequest.auth.security.SessionUser;
import it.unina.sidequest.common.api.ApiException;
import it.unina.sidequest.mission.domain.Mission;
import it.unina.sidequest.mission.repository.MissionRepository;
import it.unina.sidequest.participation.api.ParticipationDtos.MissionParticipant;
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
import org.springframework.transaction.support.TransactionTemplate;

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
    private final ParticipationAccess access;
    private final ParticipationDeadlines deadlines;
    private final TransactionTemplate tx;
    private final Clock clock;

    public ParticipationService(ParticipationRepository participations, MissionRepository missions,
                                UserRepository users, ParticipationAccess access,
                                ParticipationDeadlines deadlines, TransactionTemplate tx, Clock clock) {
        this.participations = participations;
        this.access = access;
        this.missions = missions;
        this.users = users;
        this.deadlines = deadlines;
        this.tx = tx;
        this.clock = clock;
    }

    /**
     * Accetta una missione: per le segrete il conto alla rovescia parte adesso.
     * L'indice unico sulle partecipazioni attive copre il caso di due richieste simultanee.
     */
    @Transactional
    public ParticipationView accept(SessionUser actor, Long missionId) {
        Mission mission = missions.findByIdForUpdate(missionId).orElseThrow(() -> ApiException.notFound("Missione non trovata"));
        User participant = users.findById(actor.id()).orElseThrow(() -> ApiException.notFound("Utente non trovato"));
        List<ParticipationStatus> previous = participations.findStatusesByMissionAndParticipant(missionId, actor.id());
        Instant now = clock.instant();
        Participation participation = Participation.accept(mission, participant, previous, now);
        try {
            participations.saveAndFlush(participation);
        } catch (DataIntegrityViolationException e) {
            throw ApiException.conflict(AcceptancePolicy.ALREADY_ACTIVE, "Stai gia' partecipando a questa missione");
        }
        participation.markAccepted();
        participations.save(participation); // pubblica l'evento di accettazione
        return ParticipationView.of(participation, now);
    }

    /** Lettura con controllo della scadenza: se il tempo e' finito lo stato si aggiorna prima di rispondere. */
    public ParticipationView get(SessionUser actor, Long participationId) {
        Instant now = clock.instant();
        deadlines.closeIfDue(participationId, now);
        return tx.execute(s -> ParticipationView.of(access.visibleTo(actor, participationId), now));
    }

    public ParticipationView abandon(SessionUser actor, Long participationId) {
        Instant now = clock.instant();
        deadlines.closeIfDue(participationId, now);
        return tx.execute(s -> {
            Participation participation = access.ownedBy(actor, participationId);
            // Se il tempo e' scaduto l'esito e' quello della scadenza, non l'abbandono (chiunque l'abbia chiusa).
            if (!participation.isPastDeadline(now)) {
                participation.abandon(now);
                participations.save(participation);
            }
            return ParticipationView.of(participation, now);
        });
    }

    /**
     * Chi ha accettato una missione, con stato e punteggio: solo per l'autore. Le partecipazioni scadute si
     * chiudono prima di rispondere, cosi' l'esito mostrato e' quello attuale.
     */
    public List<MissionParticipant> ofMission(SessionUser actor, Long missionId) {
        Boolean author = tx.execute(s -> missions.findById(missionId).map(m -> m.isAuthoredBy(actor.id())).orElse(null));
        if (author == null) {
            throw ApiException.notFound("Missione non trovata");
        }
        if (!author) {
            throw ApiException.forbidden("Solo l'autore della missione puo' vederne i partecipanti");
        }
        Instant now = clock.instant();
        participations.findDueIdsOfMission(missionId, now, ParticipationDeadlines.RUNNING)
                .forEach(id -> deadlines.closeIfDue(id, now));
        return tx.execute(s -> participations.findByMissionIdOrderByAcceptedAtDescIdDesc(missionId).stream()
                .map(MissionParticipant::of).toList());
    }

    public List<ParticipationSummary> mine(SessionUser actor) {
        Instant start = clock.instant();
        participations.findDueIdsOf(actor.id(), start, ParticipationDeadlines.RUNNING)
                .forEach(id -> deadlines.closeIfDue(id, start));
        return tx.execute(s -> {
            List<Participation> all = participations.findByParticipantIdOrderByAcceptedAtDescIdDesc(actor.id());
            // Dopo la lettura: l'elenco puo' contenere una missione accettata mentre la richiesta era in corso.
            Instant now = clock.instant();
            return all.stream().map(p -> ParticipationSummary.of(p, now)).toList();
        });
    }
}
