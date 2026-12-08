package it.unina.sidequest.participation.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/**
 * Calcoli del timer delle missioni segrete. Funzioni pure: tutti gli istanti vengono
 * dal Clock del server, mai dal client, quindi ricaricare la pagina, cambiare dispositivo
 * o spostare l'orologio locale non cambia il risultato.
 */
public final class TimerCalculator {

    private TimerCalculator() {
    }

    public static Instant deadline(Instant acceptedAt, Duration limit) {
        requireValid(acceptedAt, limit);
        return acceptedAt.plus(limit);
    }

    /**
     * Tempo che resta, sempre compreso tra zero e {@code limit}.
     *
     * @throws IllegalArgumentException se {@code now} precede l'accettazione o il limite non e' positivo
     */
    public static Duration remaining(Instant acceptedAt, Duration limit, Instant now) {
        requireValid(acceptedAt, limit);
        Objects.requireNonNull(now, "now");
        if (now.isBefore(acceptedAt)) {
            throw new IllegalArgumentException("now must not precede acceptedAt");
        }
        Duration left = Duration.between(now, acceptedAt.plus(limit));
        return left.isNegative() ? Duration.ZERO : left;
    }

    /** Scaduta quando il tempo residuo e' zero: allo scoccare della scadenza non si accettano piu' prove. */
    public static boolean isExpired(Instant acceptedAt, Duration limit, Instant now) {
        return remaining(acceptedAt, limit, now).isZero();
    }

    private static void requireValid(Instant acceptedAt, Duration limit) {
        Objects.requireNonNull(acceptedAt, "acceptedAt");
        Objects.requireNonNull(limit, "limit");
        if (limit.isZero() || limit.isNegative()) {
            throw new IllegalArgumentException("limit must be positive");
        }
    }
}
