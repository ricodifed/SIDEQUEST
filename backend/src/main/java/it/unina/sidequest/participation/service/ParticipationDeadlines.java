package it.unina.sidequest.participation.service;

import it.unina.sidequest.participation.domain.ParticipationStatus;
import it.unina.sidequest.participation.repository.ParticipationRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.EnumSet;
import java.util.Set;

/**
 * Chiude una partecipazione scaduta, in un solo punto per letture, prove e job schedulato.
 * Usa una transazione propria, cosi' l'esito resta salvato anche se la richiesta viene poi rifiutata,
 * e blocca la riga: se piu' richieste arrivano insieme allo scadere del tempo, la prima chiude e le
 * altre trovano la partecipazione gia' chiusa, senza errori di concorrenza.
 */
@Component
public class ParticipationDeadlines {

    /** Stati in cui il tempo scorre ancora. */
    static final Set<ParticipationStatus> RUNNING =
            EnumSet.of(ParticipationStatus.ACCEPTED, ParticipationStatus.IN_PROGRESS);

    private final ParticipationRepository participations;

    public ParticipationDeadlines(ParticipationRepository participations) {
        this.participations = participations;
    }

    /** @return {@code true} se la partecipazione era scaduta ed e' stata chiusa da questa chiamata */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean closeIfDue(Long participationId, Instant now) {
        return participations.findDueForUpdate(participationId, now, RUNNING)
                .filter(p -> p.applyDeadline(now))
                .map(participations::save)
                .isPresent();
    }
}
