package it.unina.sidequest.common.storage;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Optional;

/**
 * Formati di immagine accettati come prova. Il formato si riconosce dai primi byte del
 * file (magic number), non dal nome o dal Content-Type dichiarati dal client, che
 * potrebbero mentire.
 */
public enum ImageType {
    PNG("image/png", "png"),
    JPEG("image/jpeg", "jpg"),
    WEBP("image/webp", "webp");

    private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
    private static final byte[] JPEG_SIGNATURE = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] RIFF = "RIFF".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] WEBP_MARK = "WEBP".getBytes(StandardCharsets.US_ASCII);

    private final String mediaType;
    private final String extension;

    ImageType(String mediaType, String extension) {
        this.mediaType = mediaType;
        this.extension = extension;
    }

    public String mediaType() {
        return mediaType;
    }

    public String extension() {
        return extension;
    }

    /**
     * Riconosce il formato dall'intestazione del file e lo confronta con il tipo dichiarato.
     *
     * @param header       primi byte del file (ne bastano 12)
     * @param declaredType Content-Type inviato dal client; se presente deve essere un tipo immagine
     *                     coerente con il contenuto
     * @return il formato, oppure vuoto se il file non e' un'immagine accettata o il tipo dichiarato non torna
     */
    public static Optional<ImageType> detect(byte[] header, String declaredType) {
        if (header == null) {
            return Optional.empty();
        }
        Optional<ImageType> detected = fromSignature(header);
        if (detected.isEmpty() || declaredType == null || declaredType.isBlank()) {
            return detected;
        }
        String declared = declaredType.trim().toLowerCase();
        boolean consistent = declared.equals(detected.get().mediaType)
                || (detected.get() == JPEG && declared.equals("image/jpg"));
        return consistent ? detected : Optional.empty();
    }

    /** Il nome di un file salvato deve avere un'estensione accettata. */
    public static Optional<ImageType> fromStoredName(String name) {
        return Arrays.stream(values()).filter(t -> name.endsWith("." + t.extension)).findFirst();
    }

    private static Optional<ImageType> fromSignature(byte[] h) {
        if (startsWith(h, PNG_SIGNATURE, 0)) {
            return Optional.of(PNG);
        }
        if (startsWith(h, JPEG_SIGNATURE, 0)) {
            return Optional.of(JPEG);
        }
        if (startsWith(h, RIFF, 0) && startsWith(h, WEBP_MARK, 8)) {
            return Optional.of(WEBP);
        }
        return Optional.empty();
    }

    private static boolean startsWith(byte[] data, byte[] prefix, int offset) {
        if (data.length < offset + prefix.length) {
            return false;
        }
        for (int i = 0; i < prefix.length; i++) {
            if (data[offset + i] != prefix[i]) {
                return false;
            }
        }
        return true;
    }
}
