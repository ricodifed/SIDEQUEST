package it.unina.sidequest.auth.security;

import it.unina.sidequest.user.domain.User;
import it.unina.sidequest.user.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;
import java.util.Optional;

/**
 * Legge il cookie di sessione, verifica il JWT e ricarica l'utente dal database.
 * Se il token e' assente la richiesta prosegue come anonima. Se e' scaduto, manomesso o
 * l'utente e' stato disabilitato, il cookie viene cancellato e la richiesta prosegue
 * come anonima: le pagine pubbliche restano raggiungibili, quelle protette rispondono 401.
 */
public class JwtCookieAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserRepository users;
    private final SessionCookies cookies;

    public JwtCookieAuthenticationFilter(JwtService jwtService, UserRepository users, SessionCookies cookies) {
        this.jwtService = jwtService;
        this.users = users;
        this.cookies = cookies;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Optional<String> token = readToken(request);
        if (token.isPresent()) {
            Optional<User> user = jwtService.verify(token.get())
                    .flatMap(users::findById)
                    .filter(User::isEnabled);
            if (user.isPresent()) {
                SecurityContext context = SecurityContextHolder.createEmptyContext();
                context.setAuthentication(new SessionAuthentication(SessionUser.of(user.get())));
                SecurityContextHolder.setContext(context);
            } else {
                response.addHeader(HttpHeaders.SET_COOKIE, cookies.clear().toString());
            }
        }
        chain.doFilter(request, response);
    }

    private static Optional<String> readToken(HttpServletRequest request) {
        Cookie[] all = request.getCookies();
        if (all == null) {
            return Optional.empty();
        }
        return Arrays.stream(all)
                .filter(c -> SessionCookies.NAME.equals(c.getName()))
                .map(Cookie::getValue)
                .filter(v -> v != null && !v.isBlank())
                .findFirst();
    }
}
