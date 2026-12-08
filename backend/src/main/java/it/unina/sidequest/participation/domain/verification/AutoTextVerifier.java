package it.unina.sidequest.participation.domain.verification;

import it.unina.sidequest.mission.domain.Objective;
import it.unina.sidequest.mission.domain.VerificationType;
import it.unina.sidequest.participation.domain.Proof;
import it.unina.sidequest.participation.domain.ProgressStatus;

import java.util.Locale;

/**
 * Verifica AUTO (assunzione D5): confronto testuale che ignora maiuscole/minuscole e
 * spazi iniziali e finali. Nessuna somiglianza approssimata.
 */
public class AutoTextVerifier implements ProofVerifier {

    @Override
    public VerificationType supports() {
        return VerificationType.AUTO;
    }

    @Override
    public ProgressStatus verify(Objective objective, Proof proof) {
        return matches(objective.getExpectedAnswer(), proof.text())
                ? ProgressStatus.VERIFIED
                : ProgressStatus.REJECTED;
    }

    /** {@code true} se le due stringhe coincidono dopo trim e minuscolo; {@code null} non coincide mai. */
    public static boolean matches(String expected, String given) {
        if (expected == null || given == null) {
            return false;
        }
        return normalize(expected).equals(normalize(given));
    }

    private static String normalize(String value) {
        return value.trim().toLowerCase(Locale.ROOT);
    }
}
