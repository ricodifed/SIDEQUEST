package it.unina.sidequest.participation.domain;

/**
 * Prova inviata per un obiettivo: un testo breve, un'immagine gia' salvata, o entrambi.
 *
 * @param text      testo libero o risposta (obbligatorio per gli obiettivi AUTO)
 * @param imageName nome del file salvato dal servizio di upload, mai un percorso fornito dal client
 */
public record Proof(String text, String imageName) {

    public static final int MAX_TEXT = 1000;

    public Proof {
        text = text == null || text.isBlank() ? null : text.trim();
        imageName = imageName == null || imageName.isBlank() ? null : imageName;
        if (text == null && imageName == null) {
            throw new IllegalArgumentException("a proof needs a text or an image");
        }
        if (text != null && text.length() > MAX_TEXT) {
            throw new IllegalArgumentException("proof text must be at most " + MAX_TEXT + " characters");
        }
    }

    public boolean hasText() {
        return text != null;
    }
}
