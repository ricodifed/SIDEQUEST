package it.unina.sidequest.auth.security;

import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;

/** Autenticazione costruita dal cookie di sessione: principal = {@link SessionUser}, autorita' = ROLE_ruolo. */
public class SessionAuthentication extends AbstractAuthenticationToken {

    private final transient SessionUser user;

    public SessionAuthentication(SessionUser user) {
        super(List.of(new SimpleGrantedAuthority("ROLE_" + user.role().name())));
        this.user = user;
        setAuthenticated(true);
    }

    @Override
    public Object getCredentials() {
        return null;
    }

    @Override
    public SessionUser getPrincipal() {
        return user;
    }

    @Override
    public String getName() {
        return String.valueOf(user.id());
    }
}
