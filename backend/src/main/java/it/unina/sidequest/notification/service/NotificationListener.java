package it.unina.sidequest.notification.service;

import it.unina.sidequest.mission.domain.MissionEvent;
import it.unina.sidequest.mission.domain.MissionStatus;
import it.unina.sidequest.notification.domain.NotificationType;
import it.unina.sidequest.participation.domain.Participation;
import it.unina.sidequest.participation.domain.ParticipationEvent;
import it.unina.sidequest.participation.domain.ParticipationStatus;
import it.unina.sidequest.participation.repository.ParticipationRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Trasforma gli eventi di dominio in notifiche (R06). Ascolta solo dopo il commit della
 * transazione che li ha generati: se l'operazione fallisce, nessuna notifica parte.
 * Le notifiche si scrivono in una transazione nuova.
 */
@Component
public class NotificationListener {

    private final NotificationService notifications;
    private final ParticipationRepository participations;

    public NotificationListener(NotificationService notifications, ParticipationRepository participations) {
        this.notifications = notifications;
        this.participations = participations;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void on(ParticipationEvent e) {
        String mission = "“" + e.missionTitle() + "”";
        switch (e.kind()) {
            case ACCEPTED -> toAuthor(e, NotificationType.MISSION_ACCEPTED,
                    e.participantNickname() + " ha accettato la tua missione " + mission);
            case PROOF_AWAITING_REVIEW -> toAuthor(e, NotificationType.PROOF_SUBMITTED,
                    "Nuova prova da revisionare per " + mission + ": " + e.objectiveTitle());
            case PROOF_APPROVED -> toParticipant(e, NotificationType.PROOF_VERIFIED,
                    "La tua prova per “" + e.objectiveTitle() + "” e' stata approvata");
            case PROOF_REJECTED -> toParticipant(e, NotificationType.PROOF_REJECTED,
                    "La tua prova per “" + e.objectiveTitle() + "” e' stata rifiutata");
            case STATUS_CHANGED -> onStatusChanged(e, mission);
        }
    }

    private void onStatusChanged(ParticipationEvent e, String mission) {
        ParticipationStatus status = e.status();
        switch (status) {
            case COMPLETED -> {
                toParticipant(e, NotificationType.PARTICIPATION_STATUS_CHANGED,
                        "Missione " + mission + " completata con " + e.score() + " punti");
                toAuthor(e, NotificationType.PARTICIPATION_STATUS_CHANGED,
                        e.participantNickname() + " ha completato la tua missione " + mission);
            }
            case EXPIRED -> toParticipant(e, NotificationType.PARTICIPATION_STATUS_CHANGED,
                    "Tempo scaduto per la missione " + mission);
            case AWAITING_REVIEW -> toParticipant(e, NotificationType.PARTICIPATION_STATUS_CHANGED,
                    "Tempo scaduto per " + mission + ": l'esito dipende dalla revisione delle prove");
            case ABANDONED -> toAuthor(e, NotificationType.PARTICIPATION_STATUS_CHANGED,
                    e.participantNickname() + " ha abbandonato la tua missione " + mission);
            default -> {
                // ACCEPTED e IN_PROGRESS non generano notifiche di stato.
            }
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void on(MissionEvent e) {
        if (e.status() != MissionStatus.ARCHIVED || e.missionId() == null) {
            return;
        }
        for (Participation p : participations.findByMissionIdAndStatusIn(e.missionId(), ParticipationStatus.ACTIVE)) {
            notifications.notify(p.getParticipant().getId(), NotificationType.MISSION_STATUS_CHANGED,
                    "La missione “" + e.missionTitle() + "” e' stata archiviata", e.missionId(), p.getId());
        }
    }

    private void toAuthor(ParticipationEvent e, NotificationType type, String message) {
        notifications.notify(e.authorId(), type, message, e.missionId(), e.participationId());
    }

    private void toParticipant(ParticipationEvent e, NotificationType type, String message) {
        notifications.notify(e.participantId(), type, message, e.missionId(), e.participationId());
    }
}
