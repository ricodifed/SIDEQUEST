package it.unina.sidequest.participation.domain;

import java.util.EnumSet;
import java.util.Set;

/**
 * Ciclo di vita di una partecipazione (statechart).
 * <pre>
 * ACCEPTED --prima prova--> IN_PROGRESS --tutti gli obbligatori verificati--> COMPLETED
 * ACCEPTED / IN_PROGRESS --abbandono--> ABANDONED
 * ACCEPTED / IN_PROGRESS --scadenza senza prove in attesa--> EXPIRED
 * IN_PROGRESS --scadenza con prove obbligatorie in revisione--> AWAITING_REVIEW
 * AWAITING_REVIEW --revisioni concluse--> COMPLETED | EXPIRED
 * </pre>
 * COMPLETED, ABANDONED ed EXPIRED sono finali.
 */
public enum ParticipationStatus {
    ACCEPTED,
    IN_PROGRESS,
    AWAITING_REVIEW,
    COMPLETED,
    ABANDONED,
    EXPIRED;

    /** Stati in cui la partecipazione conta come "attiva" (vincolo D3). */
    public static final Set<ParticipationStatus> ACTIVE = EnumSet.of(ACCEPTED, IN_PROGRESS, AWAITING_REVIEW);

    public Set<ParticipationStatus> allowedNext() {
        return switch (this) {
            case ACCEPTED -> EnumSet.of(IN_PROGRESS, ABANDONED, EXPIRED);
            case IN_PROGRESS -> EnumSet.of(COMPLETED, ABANDONED, EXPIRED, AWAITING_REVIEW);
            case AWAITING_REVIEW -> EnumSet.of(COMPLETED, EXPIRED);
            case COMPLETED, ABANDONED, EXPIRED -> EnumSet.noneOf(ParticipationStatus.class);
        };
    }

    public boolean canTransitionTo(ParticipationStatus target) {
        return target != null && allowedNext().contains(target);
    }

    public boolean isActive() {
        return ACTIVE.contains(this);
    }

    public boolean isFinal() {
        return allowedNext().isEmpty();
    }

    /** Solo in questi stati il partecipante puo' inviare prove. */
    public boolean acceptsSubmissions() {
        return this == ACCEPTED || this == IN_PROGRESS;
    }
}
