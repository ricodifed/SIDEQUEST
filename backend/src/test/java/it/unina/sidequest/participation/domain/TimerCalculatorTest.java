package it.unina.sidequest.participation.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/**
 * remaining(acceptedAt, limit, now) e isExpired(acceptedAt, limit, now).
 * Classi di equivalenza su now rispetto all'intervallo [acceptedAt, acceptedAt + limit]:
 * prima (non valida), dentro, dopo. Valori limite attorno ai due estremi (+-1 secondo).
 * Classi su limit: positivo (valida), zero e negativo (non valide).
 */
class TimerCalculatorTest {

    private static final Instant ACCEPTED = Instant.parse("2026-12-08T10:00:00Z");
    private static final Duration LIMIT = Duration.ofMinutes(30);

    @DisplayName("tempo residuo ai bordi e dentro l'intervallo")
    @ParameterizedTest(name = "dopo {0}s restano {1}s, scaduta={2}")
    @CsvSource({
            "0,    1800, false",   // estremo inferiore: appena accettata
            "1,    1799, false",   // estremo inferiore + 1
            "900,  900,  false",   // valore interno
            "1799, 1,    false",   // estremo superiore - 1
            "1800, 0,    true",    // estremo superiore: scadenza esatta
            "1801, 0,    true",    // estremo superiore + 1
            "86400, 0,   true"     // molto dopo: mai negativo
    })
    void remainingIsClampedBetweenZeroAndLimit(long elapsedSeconds, long expectedSeconds, boolean expired) {
        Instant now = ACCEPTED.plusSeconds(elapsedSeconds);

        assertThat(TimerCalculator.remaining(ACCEPTED, LIMIT, now)).isEqualTo(Duration.ofSeconds(expectedSeconds));
        assertThat(TimerCalculator.isExpired(ACCEPTED, LIMIT, now)).isEqualTo(expired);
    }

    @DisplayName("now prima dell'accettazione non e' un input valido")
    @ParameterizedTest
    @ValueSource(longs = {1, 3600})
    void nowBeforeAcceptanceIsRejected(long secondsBefore) {
        Instant now = ACCEPTED.minusSeconds(secondsBefore);

        assertThatIllegalArgumentException().isThrownBy(() -> TimerCalculator.remaining(ACCEPTED, LIMIT, now));
    }

    @DisplayName("il limite deve essere positivo")
    @ParameterizedTest
    @ValueSource(longs = {0, -1, -60})
    void nonPositiveLimitIsRejected(long limitSeconds) {
        Duration limit = Duration.ofSeconds(limitSeconds);

        assertThatIllegalArgumentException().isThrownBy(() -> TimerCalculator.remaining(ACCEPTED, limit, ACCEPTED));
        assertThatIllegalArgumentException().isThrownBy(() -> TimerCalculator.deadline(ACCEPTED, limit));
    }

    @DisplayName("la scadenza dipende solo da accettazione e durata")
    @ParameterizedTest
    @CsvSource({"1, 2026-12-08T10:01:00Z", "30, 2026-12-08T10:30:00Z", "1440, 2026-12-09T10:00:00Z"})
    void deadlineIsAcceptancePlusLimit(long minutes, Instant expected) {
        assertThat(TimerCalculator.deadline(ACCEPTED, Duration.ofMinutes(minutes))).isEqualTo(expected);
    }
}
