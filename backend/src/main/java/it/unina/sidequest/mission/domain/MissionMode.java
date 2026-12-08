package it.unina.sidequest.mission.domain;

/**
 * ORDINARY: obiettivi visibili a tutti, nessun timer.
 * TIMED_SECRET: prima dell'accettazione si vede solo la presentazione; gli obiettivi
 * si svelano all'accettazione e da quel momento decorre la durata massima.
 */
public enum MissionMode {
    ORDINARY,
    TIMED_SECRET
}
