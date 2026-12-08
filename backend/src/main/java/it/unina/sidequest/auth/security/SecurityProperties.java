package it.unina.sidequest.auth.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Configurazione della sessione (sidequest.security.*), letta da variabili d'ambiente.
 *
 * @param jwtSecret      chiave HMAC-SHA256: almeno 32 byte, mai nel repository per la produzione
 * @param jwtTtlMinutes  durata del token e del cookie
 * @param cookieSecure   flag Secure del cookie: true nel profilo prod (HTTPS)
 */
@ConfigurationProperties(prefix = "sidequest.security")
public record SecurityProperties(String jwtSecret, int jwtTtlMinutes, boolean cookieSecure) {

    public SecurityProperties {
        if (jwtSecret == null || jwtSecret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("sidequest.security.jwt-secret must be at least 32 bytes");
        }
        if (jwtTtlMinutes < 1) {
            throw new IllegalStateException("sidequest.security.jwt-ttl-minutes must be positive");
        }
    }

    public Duration ttl() {
        return Duration.ofMinutes(jwtTtlMinutes);
    }
}
