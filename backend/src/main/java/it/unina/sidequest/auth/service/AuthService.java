package it.unina.sidequest.auth.service;

import it.unina.sidequest.common.api.ApiException;
import it.unina.sidequest.user.api.UserDtos.RegisterRequest;
import it.unina.sidequest.user.domain.Role;
import it.unina.sidequest.user.domain.User;
import it.unina.sidequest.user.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Registrazione e verifica delle credenziali. L'emissione del cookie e' nel controller. */
@Service
public class AuthService {

    /**
     * Hash di una password qualsiasi: si confronta anche quando l'email non esiste, cosi' il tempo di
     * risposta non rivela quali email sono registrate.
     */
    private final String dummyHash;

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, Clock clock) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.dummyHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    /** Ogni nuovo account ha ruolo USER: i ruoli superiori li assegna un admin. */
    @Transactional
    public User register(RegisterRequest request) {
        // BCrypt conta i byte: una lettera accentata ne vale due, quindi 72 caratteri possono non bastare.
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "PASSWORD_TOO_LONG",
                    "Password troppo lunga: accorciala o usa meno lettere accentate e simboli speciali");
        }
        String email = User.normalizeEmail(request.email());
        if (users.existsByEmail(email)) {
            throw ApiException.conflict("EMAIL_TAKEN", "Esiste gia' un account con questa email");
        }
        if (users.existsByNicknameIgnoreCase(request.nickname().trim())) {
            throw ApiException.conflict("NICKNAME_TAKEN", "Questo nickname e' gia' in uso");
        }
        Instant now = clock.instant();
        User user = new User(email, request.nickname(), passwordEncoder.encode(request.password()), Role.USER, now);
        user.updateProfile(request.nickname(), request.firstName(), request.lastName(), null, now);
        try {
            return users.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            // Registrazioni simultanee con gli stessi dati: decidono gli indici unici del database.
            throw ApiException.conflict("NICKNAME_TAKEN", "Email o nickname gia' in uso");
        }
    }

    @Transactional(readOnly = true)
    public User authenticate(String email, String password) {
        Optional<User> found = users.findByEmail(User.normalizeEmail(email));
        String hash = found.map(User::getPasswordHash).orElse(dummyHash);
        boolean matches = passwordEncoder.matches(password, hash);
        if (found.isEmpty() || !matches) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "BAD_CREDENTIALS", "Email o password non corretti");
        }
        if (!found.get().isEnabled()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_DISABLED", "Questo account e' stato disabilitato");
        }
        return found.get();
    }
}
