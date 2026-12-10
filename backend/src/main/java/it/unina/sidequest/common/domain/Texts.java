package it.unina.sidequest.common.domain;

/** Controlli sui testi condivisi dagli oggetti di dominio. */
public final class Texts {

    private Texts() {
    }

    public static String require(String value, String field, int min, int max) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        String trimmed = value.trim();
        if (trimmed.length() < min || trimmed.length() > max) {
            throw new IllegalArgumentException(field + " length must be between " + min + " and " + max);
        }
        return trimmed;
    }

    public static String optional(String value, String field, int max) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() > max) {
            throw new IllegalArgumentException(field + " length must be at most " + max);
        }
        return trimmed;
    }
}
