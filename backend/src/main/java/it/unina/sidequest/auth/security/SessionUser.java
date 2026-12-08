package it.unina.sidequest.auth.security;

import it.unina.sidequest.user.domain.Role;
import it.unina.sidequest.user.domain.User;

/**
 * Utente autenticato della richiesta corrente, come lo vedono controller e service.
 * Si ottiene con {@code @AuthenticationPrincipal SessionUser}.
 */
public record SessionUser(Long id, String email, String nickname, Role role) {

    public static SessionUser of(User user) {
        return new SessionUser(user.getId(), user.getEmail(), user.getNickname(), user.getRole());
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    public boolean isModeratorOrAdmin() {
        return role == Role.MODERATOR || role == Role.ADMIN;
    }
}
