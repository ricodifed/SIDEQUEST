package it.unina.sidequest.user.service;

import it.unina.sidequest.auth.security.SessionUser;
import it.unina.sidequest.common.api.ApiException;
import it.unina.sidequest.user.api.UserDtos.ChangePasswordRequest;
import it.unina.sidequest.user.api.UserDtos.UpdateProfileRequest;
import it.unina.sidequest.user.domain.User;
import it.unina.sidequest.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

/** Profilo personale: ogni operazione agisce solo sull'utente della sessione. */
@Service
public class UserService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public UserService(UserRepository users, PasswordEncoder passwordEncoder, Clock clock) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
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
        return user;
    }

    @Transactional
    public void changePassword(SessionUser current, ChangePasswordRequest request) {
        User user = load(current.id());
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "WRONG_PASSWORD", "La password attuale non e' corretta");
        }
        user.changePasswordHash(passwordEncoder.encode(request.newPassword()), clock.instant());
    }

    private User load(Long id) {
        return users.findById(id).orElseThrow(() -> ApiException.notFound("Utente"));
    }
}
