package it.unina.sidequest.user.domain;

/**
 * Ruoli della piattaforma. "Autore" non e' un ruolo: e' la relazione tra un utente
 * e le missioni che ha creato.
 */
public enum Role {
    USER,
    MODERATOR,
    ADMIN
}
