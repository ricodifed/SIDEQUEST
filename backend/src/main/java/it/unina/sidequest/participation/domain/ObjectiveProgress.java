package it.unina.sidequest.participation.domain;

import it.unina.sidequest.common.domain.DomainRuleException;
import it.unina.sidequest.mission.domain.Objective;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Stato di un obiettivo dentro una partecipazione, con l'ultima prova inviata.
 * Parte dell'aggregato Participation: si modifica solo tramite essa.
 */
@Entity
@Table(name = "objective_progress")
public class ObjectiveProgress {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "participation_id", nullable = false)
    private Participation participation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "objective_id", nullable = false)
    private Objective objective;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ProgressStatus status;

    @Column(name = "proof_text", length = Proof.MAX_TEXT)
    private String proofText;

    @Column(name = "proof_image", length = 100)
    private String proofImage;

    @Column(nullable = false)
    private int attempts;

    @Column(name = "submitted_at", nullable = false)
    private Instant submittedAt;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "review_note", length = 500)
    private String reviewNote;

    protected ObjectiveProgress() {
    }

    ObjectiveProgress(Participation participation, Objective objective) {
        this.participation = participation;
        this.objective = objective;
    }

    void recordSubmission(Proof proof, ProgressStatus outcome, Instant now) {
        if (status == ProgressStatus.VERIFIED) {
            throw new DomainRuleException("OBJECTIVE_ALREADY_VERIFIED", "Questo obiettivo e' gia' verificato");
        }
        if (status == ProgressStatus.PENDING_REVIEW) {
            throw new DomainRuleException("PROOF_UNDER_REVIEW", "La prova precedente e' ancora in revisione");
        }
        this.proofText = proof.text();
        this.proofImage = proof.imageName();
        this.status = outcome;
        this.attempts++;
        this.submittedAt = now;
        this.reviewedAt = outcome == ProgressStatus.PENDING_REVIEW ? null : now;
        this.reviewNote = null;
    }

    void recordReview(boolean approved, String note, Instant now) {
        if (status != ProgressStatus.PENDING_REVIEW) {
            throw new DomainRuleException("NOTHING_TO_REVIEW", "Non c'e' una prova in attesa di revisione");
        }
        this.status = approved ? ProgressStatus.VERIFIED : ProgressStatus.REJECTED;
        this.reviewNote = note == null || note.isBlank() ? null : note.trim();
        this.reviewedAt = now;
    }

    public Long getId() { return id; }
    public Participation getParticipation() { return participation; }
    public Objective getObjective() { return objective; }
    public ProgressStatus getStatus() { return status; }
    public String getProofText() { return proofText; }
    public String getProofImage() { return proofImage; }
    public int getAttempts() { return attempts; }
    public Instant getSubmittedAt() { return submittedAt; }
    public Instant getReviewedAt() { return reviewedAt; }
    public String getReviewNote() { return reviewNote; }
}
