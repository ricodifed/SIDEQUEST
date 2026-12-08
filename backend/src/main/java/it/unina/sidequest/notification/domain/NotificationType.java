package it.unina.sidequest.notification.domain;

/** Eventi che generano una notifica (R06). */
public enum NotificationType {
    /** All'autore: qualcuno ha accettato la sua missione. */
    MISSION_ACCEPTED,
    /** All'autore: c'e' una prova da revisionare. */
    PROOF_SUBMITTED,
    /** Al partecipante: esito della verifica di una prova. */
    PROOF_VERIFIED,
    PROOF_REJECTED,
    /** Al partecipante o all'autore: la partecipazione ha cambiato stato. */
    PARTICIPATION_STATUS_CHANGED,
    /** Ai partecipanti: la missione ha cambiato stato (per esempio e' stata archiviata). */
    MISSION_STATUS_CHANGED
}
