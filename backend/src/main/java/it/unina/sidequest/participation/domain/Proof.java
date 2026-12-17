package it.unina.sidequest.participation.domain;

/** Prova inviata per un obiettivo: un testo breve, un'immagine gia' salvata, o entrambi. */
public record Proof(String text, String imageName) {

    public static final int MAX_TEXT = 1000;

    public Proof {
        // I moduli multipart inviano ogni a capo come CRLF: si riporta a un carattere, come lo conta chi scrive.
        text = text == null || text.isBlank() ? null : text.replace("\r\n", "\n").trim();
        imageName = imageName == null || imageName.isBlank() ? null : imageName;
        if (text == null && imageName == null) {
            throw new IllegalArgumentException("La prova deve avere un testo o un'immagine");
        }
        if (text != null && text.length() > MAX_TEXT) {
            throw new IllegalArgumentException("Il testo della prova puo' avere al massimo " + MAX_TEXT + " caratteri");
        }
    }

    public boolean hasText() {
        return text != null;
    }
}
