package it.unina.sidequest.participation.service;

import it.unina.sidequest.auth.security.SessionUser;
import it.unina.sidequest.common.api.ApiException;
import it.unina.sidequest.common.storage.ImageStorage;
import it.unina.sidequest.common.storage.ImageType;
import it.unina.sidequest.mission.domain.Objective;
import it.unina.sidequest.participation.api.ParticipationDtos.ParticipationView;
import it.unina.sidequest.participation.api.ProofDtos.PendingReview;
import it.unina.sidequest.participation.domain.ObjectiveProgress;
import it.unina.sidequest.participation.domain.Participation;
import it.unina.sidequest.participation.domain.ParticipationStatus;
import it.unina.sidequest.participation.domain.Proof;
import it.unina.sidequest.participation.domain.ProgressStatus;
import it.unina.sidequest.participation.domain.verification.ProofVerifiers;
import it.unina.sidequest.participation.repository.ObjectiveProgressRepository;
import it.unina.sidequest.participation.repository.ParticipationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.time.Clock;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Prove, verifica e completamento (R05).
 *
 * <p>Ogni operazione applica prima l'eventuale scadenza in una transazione separata:
 * cosi' lo stato SCADUTA resta salvato anche quando la richiesta viene poi rifiutata
 * (per esempio una prova inviata oltre il tempo).
 */
@Service
public class ProofService {

    private final ParticipationAccess access;
    private final ParticipationRepository participations;
    private final ObjectiveProgressRepository progress;
    private final ImageStorage images;
    private final ProofVerifiers verifiers;
    private final TransactionTemplate tx;
    private final Clock clock;

    public ProofService(ParticipationAccess access, ParticipationRepository participations,
                        ObjectiveProgressRepository progress, ImageStorage images, ProofVerifiers verifiers,
                        TransactionTemplate tx, Clock clock) {
        this.access = access;
        this.participations = participations;
        this.progress = progress;
        this.images = images;
        this.verifiers = verifiers;
        this.tx = tx;
        this.clock = clock;
    }

    public ParticipationView submit(SessionUser actor, Long participationId, Long objectiveId,
                                    String text, MultipartFile image) {
        applyDeadline(participationId);
        String stored = image == null || image.isEmpty() ? null : images.store(image);
        String[] replaced = new String[1];
        try {
            ParticipationView view = tx.execute(s -> {
                Participation p = access.ownedBy(actor, participationId);
                Objective objective = ParticipationAccess.objectiveOf(p, objectiveId);
                replaced[0] = p.getProgress().stream()
                        .filter(pr -> pr.getObjective().equals(objective))
                        .map(ObjectiveProgress::getProofImage).filter(Objects::nonNull).findFirst().orElse(null);
                Instant now = clock.instant();
                p.submitProof(objective, new Proof(text, stored), verifiers, now);
                participations.saveAndFlush(p);
                return ParticipationView.of(p, now);
            });
            if (replaced[0] != null && !replaced[0].equals(stored)) {
                images.deleteQuietly(replaced[0]);
            }
            return view;
        } catch (RuntimeException e) {
            images.deleteQuietly(stored);
            throw e;
        }
    }

    public ParticipationView review(SessionUser actor, Long participationId, Long objectiveId,
                                    boolean approved, String note) {
        applyDeadline(participationId);
        return tx.execute(s -> {
            Participation p = access.reviewableBy(actor, participationId);
            Instant now = clock.instant();
            p.review(ParticipationAccess.objectiveOf(p, objectiveId), approved, note, now);
            participations.save(p);
            return ParticipationView.of(p, now);
        });
    }

    public ParticipationView complete(SessionUser actor, Long participationId) {
        applyDeadline(participationId);
        return tx.execute(s -> {
            Participation p = access.ownedBy(actor, participationId);
            Instant now = clock.instant();
            p.complete(now);
            participations.save(p);
            return ParticipationView.of(p, now);
        });
    }

    /** Prove in attesa di revisione sulle missioni create dall'utente. */
    @Transactional(readOnly = true)
    public List<PendingReview> pendingReviews(SessionUser actor) {
        return progress.findPendingForAuthor(actor.id(), ProgressStatus.PENDING_REVIEW,
                        List.of(ParticipationStatus.IN_PROGRESS, ParticipationStatus.AWAITING_REVIEW)).stream()
                .map(PendingReview::of)
                .toList();
    }

    /** Contenuto di un'immagine: equals/hashCode/toString considerano i byte, non il riferimento all'array. */
    public record StoredImage(byte[] bytes, ImageType type) {

        @Override
        public boolean equals(Object o) {
            return o instanceof StoredImage other && type == other.type && Arrays.equals(bytes, other.bytes);
        }

        @Override
        public int hashCode() {
            return 31 * Arrays.hashCode(bytes) + Objects.hashCode(type);
        }

        @Override
        public String toString() {
            return "StoredImage[type=" + type + ", bytes=" + bytes.length + "]";
        }
    }

    /** Immagine di una prova: solo per il partecipante e per l'autore della missione. */
    @Transactional(readOnly = true)
    public StoredImage image(SessionUser actor, Long participationId, Long objectiveId) {
        Participation p = access.visibleTo(actor, participationId);
        Objective objective = ParticipationAccess.objectiveOf(p, objectiveId);
        String name = p.getProgress().stream()
                .filter(pr -> pr.getObjective().equals(objective))
                .map(ObjectiveProgress::getProofImage)
                .filter(Objects::nonNull)
                .findFirst()
                .orElseThrow(() -> ApiException.notFound("Immagine non trovata"));
        ImageType type = ImageType.fromStoredName(name).orElseThrow(() -> ApiException.notFound("Immagine non trovata"));
        return new StoredImage(images.read(name), type);
    }

    private void applyDeadline(Long participationId) {
        Instant now = clock.instant();
        tx.executeWithoutResult(s -> participations.findById(participationId)
                .filter(p -> p.applyDeadline(now))
                .ifPresent(participations::save));
    }
}
