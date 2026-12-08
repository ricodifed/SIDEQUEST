package it.unina.sidequest.user.api;

import it.unina.sidequest.auth.security.SessionUser;
import it.unina.sidequest.user.api.UserDtos.AdminUserResponse;
import it.unina.sidequest.user.api.UserDtos.ChangeEnabledRequest;
import it.unina.sidequest.user.api.UserDtos.ChangeRoleRequest;
import it.unina.sidequest.user.api.UserDtos.PageResponse;
import it.unina.sidequest.user.domain.User;
import it.unina.sidequest.user.service.AdminUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequestMapping("/api/admin/users")
@Tag(name = "Amministrazione", description = "Gestione account (solo ADMIN)")
public class AdminUserController {

    private final AdminUserService adminUserService;

    public AdminUserController(AdminUserService adminUserService) {
        this.adminUserService = adminUserService;
    }

    @GetMapping
    @Operation(summary = "Elenco account, con ricerca per email o nickname")
    public PageResponse<AdminUserResponse> list(@AuthenticationPrincipal SessionUser actor,
                                                @RequestParam(required = false) String q,
                                                @RequestParam(defaultValue = "0") @Min(0) int page,
                                                @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        Page<User> result = adminUserService.search(actor, q, PageRequest.of(page, size, Sort.by("id")));
        return new PageResponse<>(result.map(AdminUserResponse::of).getContent(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @PatchMapping("/{id}/role")
    @Operation(summary = "Cambia il ruolo di un account")
    public AdminUserResponse changeRole(@AuthenticationPrincipal SessionUser actor, @PathVariable Long id,
                                        @Valid @RequestBody ChangeRoleRequest request) {
        return AdminUserResponse.of(adminUserService.changeRole(actor, id, request.role()));
    }

    @PatchMapping("/{id}/enabled")
    @Operation(summary = "Abilita o disabilita un account")
    public AdminUserResponse setEnabled(@AuthenticationPrincipal SessionUser actor, @PathVariable Long id,
                                        @Valid @RequestBody ChangeEnabledRequest request) {
        return AdminUserResponse.of(adminUserService.setEnabled(actor, id, request.enabled()));
    }
}
