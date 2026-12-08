package it.unina.sidequest.mission.service;

/**
 * Cio' che il modulo missioni deve sapere sulle partecipazioni, senza dipendere dal
 * modulo partecipazioni (che invece dipende dalle missioni). L'implementazione sta in
 * {@code participation.service}: le dipendenze tra package restano a senso unico.
 */
public interface MissionUsage {

    /** Quante partecipazioni (in qualsiasi stato) ha la missione. */
    long participantsCount(Long missionId);

    default boolean hasParticipants(Long missionId) {
        return participantsCount(missionId) > 0;
    }
}
