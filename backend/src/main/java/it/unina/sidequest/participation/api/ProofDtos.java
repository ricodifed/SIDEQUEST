package it.unina.sidequest.participation.api;

import it.unina.sidequest.participation.domain.ObjectiveProgress;
import it.unina.sidequest.participation.domain.Participation;
import it.unina.sidequest.participation.domain.ParticipationStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class ProofDtos {

    private ProofDtos() {
    }

    public record ReviewRequest(@NotNull Boolean approved, @Size(max = 500) String note) {
    }

    /** Una prova da revisionare, per la coda dell'autore. */
    public record PendingReview(Long participationId, ParticipationStatus participationStatus, Long missionId,
                                String missionTitle, String participantNickname, Long objectiveId,
                                String objectiveTitle, int points, boolean mandatory, String proofText,
                                boolean hasImage, int attempts, Instant submittedAt) {
        public static PendingReview of(ObjectiveProgress pr) {
            Participation p = pr.getParticipation();
            return new PendingReview(p.getId(), p.getStatus(), p.getMission().getId(), p.getMission().getTitle(),
                    p.getParticipant().getNickname(), pr.getObjective().getId(), pr.getObjective().getTitle(),
                    pr.getObjective().getPoints(), pr.getObjective().isMandatory(), pr.getProofText(),
                    pr.getProofImage() != null, pr.getAttempts(), pr.getSubmittedAt());
        }
    }
}
