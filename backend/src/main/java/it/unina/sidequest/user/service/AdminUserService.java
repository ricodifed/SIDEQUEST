package it.unina.sidequest.user.service;

import it.unina.sidequest.auth.security.SessionUser;
import it.unina.sidequest.common.api.ApiException;
import it.unina.sidequest.user.domain.Role;
import it.unina.sidequest.user.domain.User;
import it.unina.sidequest.user.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

/**
 * Funzioni amministrative sugli account. Il ruolo ADMIN e' gia' richiesto dalla
 * configurazione di sicurezza per /api/admin/**; qui si ricontrolla comunque, perche'
 * il service potrebbe essere chiamato anche da altri punti.
 */
@Service
public class AdminUserService {

    private final UserRepository users;
    private final Clock clock;

    public AdminUserService(UserRepository users, Clock clock) {
        this.users = users;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Page<User> search(SessionUser actor, String query, Pageable pageable) {
        requireAdmin(actor);
        if (query == null || query.isBlank()) {
            return users.findAll(pageable);
        }
        String q = query.trim();
        return users.findByEmailContainingIgnoreCaseOrNicknameContainingIgnoreCase(q, q, pageable);
    }

    @Transactional
    public User changeRole(SessionUser actor, Long userId, Role role) {
        requireAdmin(actor);
        requireNotSelf(actor, userId);
        User user = load(userId);
        user.changeRole(role, clock.instant());
        return user;
    }

    @Transactional
    public User setEnabled(SessionUser actor, Long userId, boolean enabled) {
        requireAdmin(actor);
        requireNotSelf(actor, userId);
        User user = load(userId);
        user.setEnabled(enabled, clock.instant());
        return user;
    }

    private static void requireAdmin(SessionUser actor) {
        if (actor == null || !actor.isAdmin()) {
            throw ApiException.forbidden("Operazione riservata agli amministratori");
        }
    }

    /** Un admin non puo' togliersi il ruolo o disabilitarsi: la piattaforma resterebbe senza gestori. */
    private static void requireNotSelf(SessionUser actor, Long userId) {
        if (actor.id().equals(userId)) {
            throw ApiException.conflict("SELF_MODIFICATION", "Non puoi modificare il tuo stesso account da qui");
        }
    }

    private User load(Long id) {
        return users.findById(id).orElseThrow(() -> ApiException.notFound("Utente non trovato"));
    }
}
