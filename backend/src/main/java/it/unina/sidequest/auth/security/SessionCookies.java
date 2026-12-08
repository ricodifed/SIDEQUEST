package it.unina.sidequest.auth.security;

import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Cookie di sessione: HttpOnly (non leggibile da JavaScript), SameSite=Strict (non inviato
 * da richieste partite da altri siti), Secure nel profilo prod, valido per tutte le API.
 */
@Component
public class SessionCookies {

    public static final String NAME = "SQ_SESSION";
    private static final String PATH = "/api";

    private final SecurityProperties properties;

    public SessionCookies(SecurityProperties properties) {
        this.properties = properties;
    }

    public ResponseCookie create(String token) {
        return base(token).maxAge(properties.ttl()).build();
    }

    /** Il client non puo' cancellare un cookie HttpOnly: lo sovrascrive il server con uno scaduto. */
    public ResponseCookie clear() {
        return base("").maxAge(Duration.ZERO).build();
    }

    private ResponseCookie.ResponseCookieBuilder base(String value) {
        return ResponseCookie.from(NAME, value)
                .httpOnly(true)
                .secure(properties.cookieSecure())
                .sameSite("Strict")
                .path(PATH);
    }
}
