package it.unina.sidequest.participation.domain;

import it.unina.sidequest.common.domain.DomainRuleException;
import it.unina.sidequest.mission.domain.Mission;

import java.util.Collection;
import java.util.Objects;

/**
 * Chi puo' accettare una missione (assunzioni D2, D3, D9). Le regole sono controllate
 * in quest'ordine e la prima violata decide l'errore.
 */
public final class AcceptancePolicy {

    public static final String MISSION_NOT_AVAILABLE = "MISSION_NOT_AVAILABLE";
    public static final String OWN_MISSION = "OWN_MISSION";
    public static final String ALREADY_ACTIVE = "ALREADY_ACTIVE";
    public static final String ALREADY_COMPLETED = "ALREADY_COMPLETED";
    public static final String SECRET_ALREADY_ATTEMPTED = "SECRET_ALREADY_ATTEMPTED";

    private AcceptancePolicy() {
    }

    /**
     * @param previousAttempts stati delle partecipazioni precedenti dello stesso utente alla stessa missione
     * @throws DomainRuleException con uno dei codici pubblici di questa classe
     */
    public static void check(Mission mission, Long userId, Collection<ParticipationStatus> previousAttempts) {
        Objects.requireNonNull(mission, "mission");
        Objects.requireNonNull(userId, "userId");
        Objects.requireNonNull(previousAttempts, "previousAttempts");

        if (!mission.isOpenForAcceptance()) {
            throw new DomainRuleException(MISSION_NOT_AVAILABLE, "La missione non e' disponibile");
        }
        if (mission.isAuthoredBy(userId)) {
            throw new DomainRuleException(OWN_MISSION, "Non puoi accettare una missione che hai creato");
        }
        if (previousAttempts.stream().anyMatch(ParticipationStatus::isActive)) {
            throw new DomainRuleException(ALREADY_ACTIVE, "Stai gia' partecipando a questa missione");
        }
        if (previousAttempts.contains(ParticipationStatus.COMPLETED)) {
            throw new DomainRuleException(ALREADY_COMPLETED, "Hai gia' completato questa missione");
        }
        if (mission.isSecret() && !previousAttempts.isEmpty()) {
            throw new DomainRuleException(SECRET_ALREADY_ATTEMPTED,
                    "Gli obiettivi di questa missione segreta ti sono gia' stati svelati");
        }
    }
}
