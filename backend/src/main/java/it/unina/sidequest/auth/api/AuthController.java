package it.unina.sidequest.auth.api;

import it.unina.sidequest.auth.security.JwtService;
import it.unina.sidequest.auth.security.SessionCookies;
import it.unina.sidequest.auth.security.SessionUser;
import it.unina.sidequest.auth.service.AuthService;
import it.unina.sidequest.user.api.UserDtos.LoginRequest;
import it.unina.sidequest.user.api.UserDtos.NicknameAvailability;
import it.unina.sidequest.user.api.UserDtos.ProfileResponse;
import it.unina.sidequest.user.api.UserDtos.RegisterRequest;
import it.unina.sidequest.user.api.UserDtos.SessionResponse;
import it.unina.sidequest.user.domain.User;
import it.unina.sidequest.user.repository.UserRepository;
import it.unina.sidequest.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticazione", description = "Registrazione, accesso e uscita (cookie di sessione HttpOnly)")
public class AuthController {

    private final AuthService authService;
    private final JwtService jwtService;
    private final SessionCookies cookies;
    private final UserRepository users;
    private final UserService userService;

    public AuthController(AuthService authService, JwtService jwtService, SessionCookies cookies, UserRepository users,
                          UserService userService) {
        this.userService = userService;
        this.authService = authService;
        this.jwtService = jwtService;
        this.cookies = cookies;
        this.users = users;
    }

    @PostMapping("/register")
    @Operation(summary = "Crea un account USER e apre la sessione")
    public ResponseEntity<ProfileResponse> register(@Valid @RequestBody RegisterRequest request) {
        User user = authService.register(request);
        return withSession(HttpStatus.CREATED, user);
    }

    @PostMapping("/login")
    @Operation(summary = "Verifica le credenziali e imposta il cookie di sessione")
    public ResponseEntity<ProfileResponse> login(@Valid @RequestBody LoginRequest request) {
        User user = authService.authenticate(request.email(), request.password());
        return withSession(HttpStatus.OK, user);
    }

    @PostMapping("/logout")
    @Operation(summary = "Cancella il cookie di sessione")
    public ResponseEntity<Void> logout() {
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookies.clear().toString())
                .build();
    }

    @GetMapping("/nickname-availability")
    @Operation(summary = "Verifica se un nickname e' valido e libero (usato mentre si compila il modulo)")
    public NicknameAvailability nicknameAvailability(@AuthenticationPrincipal SessionUser current,
                                                     @RequestParam String nickname) {
        return userService.nicknameAvailability(current, nickname);
    }

    @GetMapping("/session")
    @Operation(summary = "Utente della sessione corrente, se presente (sempre 200)")
    public SessionResponse session(@AuthenticationPrincipal SessionUser current) {
        if (current == null) {
            return SessionResponse.anonymous();
        }
        return users.findById(current.id()).map(SessionResponse::of).orElseGet(SessionResponse::anonymous);
    }

    private ResponseEntity<ProfileResponse> withSession(HttpStatus status, User user) {
        String token = jwtService.issue(user.getId());
        return ResponseEntity.status(status)
                .header(HttpHeaders.SET_COOKIE, cookies.create(token).toString())
                .body(ProfileResponse.of(user));
    }
}
