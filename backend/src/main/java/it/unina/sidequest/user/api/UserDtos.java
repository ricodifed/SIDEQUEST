package it.unina.sidequest.user.api;

import it.unina.sidequest.user.domain.Role;
import it.unina.sidequest.user.domain.User;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;

/**
 * DTO di account e profilo. Le regole di validazione sono le stesse usate dal front-end
 * (vedi frontend/src/app/core/validation.ts).
 */
public final class UserDtos {

    public static final String NICKNAME_PATTERN = "^[A-Za-z0-9_.-]{3,30}$";
    public static final String NICKNAME_MESSAGE = "3-30 caratteri: lettere, numeri, punto, trattino o underscore";
    /** Almeno una lettera e una cifra; 72 e' il massimo che BCrypt considera. */
    @SuppressWarnings("java:S2068") // regola di formato della password, non una password
    public static final String PASSWORD_PATTERN = "^(?=.*[A-Za-z])(?=.*\\d).{8,72}$";
    @SuppressWarnings("java:S2068") // messaggio di errore, non una password
    public static final String PASSWORD_MESSAGE = "8-72 caratteri, con almeno una lettera e una cifra";

    private UserDtos() {
    }

    public record RegisterRequest(
            @NotBlank @Email(message = "Email non valida") @Size(max = 254) String email,
            @NotBlank @Pattern(regexp = NICKNAME_PATTERN, message = NICKNAME_MESSAGE) String nickname,
            @NotBlank @Pattern(regexp = PASSWORD_PATTERN, message = PASSWORD_MESSAGE) String password,
            @Size(max = 60) String firstName,
            @Size(max = 60) String lastName) {
    }

    public record LoginRequest(@NotBlank String email, @NotBlank String password) {
    }

    public record UpdateProfileRequest(
            @NotBlank @Pattern(regexp = NICKNAME_PATTERN, message = NICKNAME_MESSAGE) String nickname,
            @Size(max = 60) String firstName,
            @Size(max = 60) String lastName,
            @Size(max = 500) String bio) {
    }

    /**
     * Esito della verifica di un nickname.
     *
     * @param valid     rispetta il formato
     * @param available nessun altro account lo usa (senza distinzione maiuscole/minuscole)
     */
    public record NicknameAvailability(String nickname, boolean valid, boolean available) {
    }

    /** Profilo completo: solo per il proprietario. */
    public record ProfileResponse(Long id, String email, String nickname, Role role,
                                  String firstName, String lastName, String bio, Instant createdAt) {
        public static ProfileResponse of(User u) {
            return new ProfileResponse(u.getId(), u.getEmail(), u.getNickname(), u.getRole(),
                    u.getFirstName(), u.getLastName(), u.getBio(), u.getCreatedAt());
        }
    }

    public record SessionResponse(boolean authenticated, ProfileResponse user) {
        public static SessionResponse anonymous() {
            return new SessionResponse(false, null);
        }

        public static SessionResponse of(User u) {
            return new SessionResponse(true, ProfileResponse.of(u));
        }
    }

    /** Vista per l'area amministrativa. */
    public record AdminUserResponse(Long id, String email, String nickname, Role role,
                                    boolean enabled, Instant createdAt) {
        public static AdminUserResponse of(User u) {
            return new AdminUserResponse(u.getId(), u.getEmail(), u.getNickname(), u.getRole(),
                    u.isEnabled(), u.getCreatedAt());
        }
    }

    public record ChangeRoleRequest(@NotNull Role role) {
    }

    public record ChangeEnabledRequest(@NotNull Boolean enabled) {
    }

}
