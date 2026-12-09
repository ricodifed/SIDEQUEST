package it.unina.sidequest.user.domain;

/**
 * Ruoli della piattaforma: utente e amministratore (funzioni amministrative di R01).
 * "Autore" non e' un ruolo: e' la relazione tra un utente e le missioni che ha creato.
 */
public enum Role {
    USER,
    ADMIN
}
