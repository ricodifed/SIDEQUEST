package it.unina.sidequest.user.api;

import it.unina.sidequest.auth.security.SessionUser;
import it.unina.sidequest.user.api.UserDtos.ChangePasswordRequest;
import it.unina.sidequest.user.api.UserDtos.ProfileResponse;
import it.unina.sidequest.user.api.UserDtos.UpdateProfileRequest;
import it.unina.sidequest.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users/me")
@Tag(name = "Profilo", description = "Dati personali dell'utente autenticato")
public class ProfileController {

    private final UserService userService;

    public ProfileController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    @Operation(summary = "Il mio profilo")
    public ProfileResponse get(@AuthenticationPrincipal SessionUser current) {
        return ProfileResponse.of(userService.profile(current));
    }

    @PutMapping
    @Operation(summary = "Modifica nickname e dati personali")
    public ProfileResponse update(@AuthenticationPrincipal SessionUser current,
                                  @Valid @RequestBody UpdateProfileRequest request) {
        return ProfileResponse.of(userService.updateProfile(current, request));
    }

    @PutMapping("/password")
    @Operation(summary = "Cambia password (serve quella attuale)")
    public ResponseEntity<Void> changePassword(@AuthenticationPrincipal SessionUser current,
                                               @Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(current, request);
        return ResponseEntity.noContent().build();
    }
}
