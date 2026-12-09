package it.unina.sidequest.exploration.api;

import it.unina.sidequest.auth.security.SessionUser;
import it.unina.sidequest.exploration.api.ExplorationDtos.NearbyResult;
import it.unina.sidequest.exploration.service.NearbyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Missioni vicine a una posizione (R20), anche senza login. */
@RestController
@Validated
@Tag(name = "Missioni vicine (R20)", description = "Missioni pubblicate entro un raggio, ordinate per distanza")
public class NearbyController {

    private final NearbyService service;

    public NearbyController(NearbyService service) {
        this.service = service;
    }

    @GetMapping("/api/missions/nearby")
    @Operation(summary = "Missioni entro radiusKm dal punto, dalla piu' vicina (distanza Haversine calcolata dal server)")
    public NearbyResult nearby(
            @AuthenticationPrincipal SessionUser viewer,
            @RequestParam @DecimalMin("-90") @DecimalMax("90") double lat,
            @RequestParam @DecimalMin("-180") @DecimalMax("180") double lng,
            @Parameter(description = "Raggio in km (0,1-50, default 5)")
            @RequestParam(defaultValue = "5") @DecimalMin("0.1") @DecimalMax("50") double radiusKm) {
        return service.nearby(viewer, lat, lng, radiusKm);
    }
}
