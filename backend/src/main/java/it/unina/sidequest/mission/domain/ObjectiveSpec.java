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
        title = Texts.require(title, "title", 1, 100);
        description = Texts.optional(description, "description", 1000);
        Objects.requireNonNull(verificationType, "verificationType");
        if (points < 0 || points > MAX_POINTS) {
            throw new IllegalArgumentException("points must be between 0 and " + MAX_POINTS);
        }
        if (verificationType == VerificationType.AUTO) {
            expectedAnswer = Texts.require(expectedAnswer, "expectedAnswer", 1, 200);
        } else if (expectedAnswer != null && !expectedAnswer.isBlank()) {
            throw new IllegalArgumentException("expectedAnswer is only allowed for AUTO objectives");
        } else {
            expectedAnswer = null;
        }
    }
}
