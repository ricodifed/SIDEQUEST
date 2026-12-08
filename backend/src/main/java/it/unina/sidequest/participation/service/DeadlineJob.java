package it.unina.sidequest.participation.service;

import it.unina.sidequest.participation.domain.Participation;
import it.unina.sidequest.participation.domain.ParticipationStatus;
import it.unina.sidequest.participation.repository.ParticipationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;

/**
 * Chiude periodicamente le partecipazioni scadute anche se nessuno le apre (R04).
 * Ogni partecipazione si aggiorna nella propria transazione: un conflitto con una
 * richiesta dell'utente (versione ottimistica) salta solo quella, che verra' chiusa
 * alla lettura successiva o al giro dopo.
 */
@Component
public class DeadlineJob {

    private static final Logger log = LoggerFactory.getLogger(DeadlineJob.class);
    private static final EnumSet<ParticipationStatus> OPEN =
            EnumSet.of(ParticipationStatus.ACCEPTED, ParticipationStatus.IN_PROGRESS);

    private final ParticipationRepository participations;
    private final TransactionTemplate tx;
    private final Clock clock;

    public DeadlineJob(ParticipationRepository participations, TransactionTemplate tx, Clock clock) {
        this.participations = participations;
        this.tx = tx;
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
        List<Long> due = tx.execute(s -> participations.findOpenPastDeadline(now, OPEN).stream()
                .map(Participation::getId).toList());
        int closed = 0;
        for (Long id : due == null ? List.<Long>of() : due) {
            try {
                Boolean changed = tx.execute(s -> participations.findById(id)
                        .filter(p -> p.applyDeadline(now))
                        .map(p -> participations.save(p) != null)
                        .orElse(false));
                if (Boolean.TRUE.equals(changed)) {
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
