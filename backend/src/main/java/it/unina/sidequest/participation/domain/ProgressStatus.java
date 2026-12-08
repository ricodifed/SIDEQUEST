package it.unina.sidequest.participation.domain;

/** Esito della verifica della prova di un singolo obiettivo. */
public enum ProgressStatus {
    /** Prova REVIEW inviata, in attesa della decisione dell'autore. */
    PENDING_REVIEW,
    VERIFIED,
    /** Prova rifiutata: il partecipante puo' riprovare finche' la partecipazione accetta prove. */
    REJECTED
}
