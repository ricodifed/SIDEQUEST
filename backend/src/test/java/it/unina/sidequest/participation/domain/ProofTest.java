package it.unina.sidequest.participation.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProofTest {

    /** Nei moduli multipart il browser trasforma ogni a capo in due caratteri (CRLF): non deve accorciare il limite. */
    @Test
    void lineBreaksCountAsOneCharacter() {
        String typed = "r\n".repeat(10) + "x".repeat(Proof.MAX_TEXT - 20);

        assertThat(new Proof(typed.replace("\n", "\r\n"), null).text()).isEqualTo(typed);
    }

    @Test
    void textOverTheLimitIsRefused() {
        String tooLong = "x".repeat(Proof.MAX_TEXT + 1);

        assertThatThrownBy(() -> new Proof(tooLong, null)).isInstanceOf(IllegalArgumentException.class);
    }
}
