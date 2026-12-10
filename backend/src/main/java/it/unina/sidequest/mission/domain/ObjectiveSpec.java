package it.unina.sidequest.mission.domain;

import it.unina.sidequest.common.domain.Texts;
import java.util.Objects;

/**
 * Dati di un obiettivo come li scrive l'autore. Il costruttore applica le regole:
 * la risposta attesa c'e' se e solo se la verifica e' AUTO.
 */
public record ObjectiveSpec(
        String title,
        String description,
        int points,
        boolean mandatory,
        VerificationType verificationType,
        String expectedAnswer) {

    public static final int MAX_POINTS = 1000;

    public ObjectiveSpec {
        title = Texts.require(title, "Titolo dell'obiettivo", 1, 100);
        description = Texts.optional(description, "Descrizione dell'obiettivo", 1000);
        Objects.requireNonNull(verificationType, "verificationType");
        if (points < 0 || points > MAX_POINTS) {
            throw new IllegalArgumentException("Un obiettivo vale da 0 a " + MAX_POINTS + " punti");
        }
        if (verificationType == VerificationType.AUTO) {
            expectedAnswer = Texts.require(expectedAnswer, "Risposta attesa", 1, 200);
        } else if (expectedAnswer != null && !expectedAnswer.isBlank()) {
            throw new IllegalArgumentException("La risposta attesa e' prevista solo per la verifica automatica");
        } else {
            expectedAnswer = null;
        }
    }
}
