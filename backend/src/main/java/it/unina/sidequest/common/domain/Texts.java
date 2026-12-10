package it.unina.sidequest.common.domain;

/** Controlli sui testi condivisi dagli oggetti di dominio. I messaggi arrivano all'utente: {@code label} e' il nome del campo in italiano. */
public final class Texts {

    private Texts() {
    }

    public static String require(String value, String label, int min, int max) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + ": campo obbligatorio");
        }
        String trimmed = value.trim();
        if (trimmed.length() < min || trimmed.length() > max) {
            throw new IllegalArgumentException(label + ": da " + min + " a " + max + " caratteri");
        }
        return trimmed;
    }

    public static String optional(String value, String label, int max) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() > max) {
            throw new IllegalArgumentException(label + ": al massimo " + max + " caratteri");
        }
        return trimmed;
    }
}
