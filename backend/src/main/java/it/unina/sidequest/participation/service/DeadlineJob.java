package it.unina.sidequest.participation.service;

import it.unina.sidequest.participation.repository.ParticipationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;

/**
 * Chiude periodicamente le partecipazioni scadute anche se nessuno le apre (R04).
 * Ogni partecipazione si aggiorna nella propria transazione: un conflitto con una
 * richiesta dell'utente (versione ottimistica) salta solo quella, che verra' chiusa
 * alla lettura successiva o al giro dopo.
 */
@Component
public class DeadlineJob {

    private static final Logger log = LoggerFactory.getLogger(DeadlineJob.class);

    private final ParticipationRepository participations;
    private final ParticipationDeadlines deadlines;
    private final Clock clock;

    public DeadlineJob(ParticipationRepository participations, ParticipationDeadlines deadlines, Clock clock) {
        this.participations = participations;
        this.deadlines = deadlines;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${sidequest.participations.deadline-check-ms:30000}",
            initialDelayString = "${sidequest.participations.deadline-check-ms:30000}")
    public void closeExpired() {
        run();
    }

    /** @return quante partecipazioni sono state chiuse in questo giro */
    public int run() {
        Instant now = clock.instant();
        int closed = 0;
        for (Long id : participations.findDueIds(now, ParticipationDeadlines.RUNNING)) {
            try {
                if (deadlines.closeIfDue(id, now)) {
                    closed++;
                }
            } catch (OptimisticLockingFailureException e) {
                log.debug("Partecipazione {} modificata in parallelo, riprovo al prossimo giro", id);
            }
        }
        if (closed > 0) {
            log.info("Chiuse {} partecipazioni scadute", closed);
        }
        return closed;
    }
}
