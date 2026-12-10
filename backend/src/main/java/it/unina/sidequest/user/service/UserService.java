package it.unina.sidequest.user.service;

import it.unina.sidequest.auth.security.SessionUser;
import it.unina.sidequest.common.api.ApiException;
import it.unina.sidequest.user.api.UserDtos;
import it.unina.sidequest.user.api.UserDtos.NicknameAvailability;
import it.unina.sidequest.user.api.UserDtos.UpdateProfileRequest;
import it.unina.sidequest.user.domain.User;
import it.unina.sidequest.user.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.regex.Pattern;

/** Profilo personale: ogni modifica agisce solo sull'utente della sessione. */
@Service
public class UserService {

    private static final Pattern NICKNAME_FORMAT = Pattern.compile(UserDtos.NICKNAME_PATTERN);

    private final UserRepository users;
    private final Clock clock;

    public UserService(UserRepository users, Clock clock) {
        this.users = users;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public User profile(SessionUser current) {
        return load(current.id());
    }

    @Transactional
    public User updateProfile(SessionUser current, UpdateProfileRequest request) {
        User user = load(current.id());
        String nickname = request.nickname().trim();
        if (!nickname.equalsIgnoreCase(user.getNickname()) && users.existsByNicknameIgnoreCase(nickname)) {
            throw ApiException.conflict("NICKNAME_TAKEN", "Questo nickname e' gia' in uso");
        }
        user.updateProfile(nickname, request.firstName(), request.lastName(), request.bio(), clock.instant());
        try {
            users.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            // Due richieste simultanee con lo stesso nickname: decide l'indice unico del database.
            throw ApiException.conflict("NICKNAME_TAKEN", "Questo nickname e' gia' in uso");
        }
        return user;
    }

    /**
     * Il nickname e' libero? Per chi ha gia' una sessione, il proprio nickname attuale e' libero
     * (anche con maiuscole diverse). La stessa regola e' ricontrollata al salvataggio.
     */
    @Transactional(readOnly = true)
    public NicknameAvailability nicknameAvailability(SessionUser current, String nickname) {
        String candidate = nickname == null ? "" : nickname.trim();
        boolean valid = NICKNAME_FORMAT.matcher(candidate).matches();
        if (!valid) {
            return new NicknameAvailability(candidate, false, false);
        }
        boolean own = current != null && candidate.equalsIgnoreCase(current.nickname());
        return new NicknameAvailability(candidate, true, own || !users.existsByNicknameIgnoreCase(candidate));
    }

    private User load(Long id) {
        return users.findById(id).orElseThrow(() -> ApiException.notFound("Utente non trovato"));
    }
}
