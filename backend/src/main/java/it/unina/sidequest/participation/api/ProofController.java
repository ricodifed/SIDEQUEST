package it.unina.sidequest.participation.api;

import it.unina.sidequest.auth.security.SessionUser;
import it.unina.sidequest.participation.api.ParticipationDtos.ParticipationView;
import it.unina.sidequest.participation.api.ProofDtos.PendingReview;
import it.unina.sidequest.participation.api.ProofDtos.ReviewRequest;
import it.unina.sidequest.participation.service.ProofService;
import it.unina.sidequest.participation.service.ProofService.StoredImage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.util.List;

@RestController
@Tag(name = "Prove", description = "Invio delle prove, revisione dell'autore ed esito (R05)")
public class ProofController {

    private final ProofService service;

    public ProofController(ProofService service) {
        this.service = service;
    }

    @PostMapping(value = "/api/participations/{id}/objectives/{objectiveId}/proof",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Invia la prova di un obiettivo: testo e/o immagine (PNG, JPEG, WebP, max 5 MB)")
    public ParticipationView submit(@AuthenticationPrincipal SessionUser actor, @PathVariable Long id,
                                    @PathVariable Long objectiveId,
                                    @RequestParam(required = false) String text,
                                    @RequestPart(required = false) MultipartFile image) {
        return service.submit(actor, id, objectiveId, text, image);
    }

    @PostMapping("/api/participations/{id}/objectives/{objectiveId}/review")
    @Operation(summary = "L'autore approva o rifiuta una prova in revisione")
    public ParticipationView review(@AuthenticationPrincipal SessionUser actor, @PathVariable Long id,
                                    @PathVariable Long objectiveId, @Valid @RequestBody ReviewRequest request) {
        return service.review(actor, id, objectiveId, request.approved(), request.note());
    }

    @PostMapping("/api/participations/{id}/complete")
    @Operation(summary = "Conclude la missione quando gli obiettivi obbligatori sono verificati")
    public ParticipationView complete(@AuthenticationPrincipal SessionUser actor, @PathVariable Long id) {
        return service.complete(actor, id);
    }

    @GetMapping("/api/participations/{id}/objectives/{objectiveId}/image")
    @Operation(summary = "Immagine della prova (partecipante e autore)")
    public ResponseEntity<byte[]> image(@AuthenticationPrincipal SessionUser actor, @PathVariable Long id,
                                        @PathVariable Long objectiveId) {
        StoredImage image = service.image(actor, id, objectiveId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.type().mediaType()))
                .cacheControl(CacheControl.maxAge(Duration.ofMinutes(10)).cachePrivate())
                .header("X-Content-Type-Options", "nosniff")
                .header("Content-Disposition", "inline")
                .body(image.bytes());
    }

    @GetMapping("/api/me/reviews")
    @Operation(summary = "Prove da revisionare sulle mie missioni")
    public List<PendingReview> pendingReviews(@AuthenticationPrincipal SessionUser actor) {
        return service.pendingReviews(actor);
    }
}
