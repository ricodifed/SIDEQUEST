package it.unina.sidequest.common.storage;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * detect(header, declaredType). Classi di equivalenza:
 * contenuto (PNG, JPEG, WebP, non immagine, intestazione troncata) x tipo dichiarato
 * (assente, coerente, alias image/jpg, incoerente, non immagine).
 */
class ImageTypeTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0, 0, 0, 13};
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 16, 'J', 'F', 'I', 'F', 0, 1};
    private static final byte[] WEBP = "RIFF\0\0\0\0WEBP".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] TEXT = "<script>x</sc".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] TRUNCATED_PNG = {(byte) 0x89, 'P', 'N'};
    private static final byte[] RIFF_NOT_WEBP = "RIFF\0\0\0\0WAVE".getBytes(StandardCharsets.US_ASCII);

    static Stream<Arguments> cases() {
        return Stream.of(
                Arguments.of("png senza tipo", PNG, null, Optional.of(ImageType.PNG)),
                Arguments.of("png coerente", PNG, "image/png", Optional.of(ImageType.PNG)),
                Arguments.of("jpeg coerente", JPEG, "image/jpeg", Optional.of(ImageType.JPEG)),
                Arguments.of("jpeg alias image/jpg", JPEG, "IMAGE/JPG", Optional.of(ImageType.JPEG)),
                Arguments.of("webp coerente", WEBP, "image/webp", Optional.of(ImageType.WEBP)),
                Arguments.of("png dichiarato jpeg", PNG, "image/jpeg", Optional.empty()),
                Arguments.of("png dichiarato testo", PNG, "text/html", Optional.empty()),
                Arguments.of("testo dichiarato png", TEXT, "image/png", Optional.empty()),
                Arguments.of("testo senza tipo", TEXT, null, Optional.empty()),
                Arguments.of("intestazione troncata", TRUNCATED_PNG, "image/png", Optional.empty()),
                Arguments.of("RIFF ma non WebP", RIFF_NOT_WEBP, "image/webp", Optional.empty()),
                Arguments.of("nessun contenuto", null, "image/png", Optional.empty()));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("cases")
    void typeComesFromContentAndMustMatchTheDeclaredOne(String name, byte[] header, String declared,
                                                        Optional<ImageType> expected) {
        assertThat(ImageType.detect(header, declared)).isEqualTo(expected);
    }
}
