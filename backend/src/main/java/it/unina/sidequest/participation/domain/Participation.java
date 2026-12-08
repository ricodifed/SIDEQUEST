package it.unina.sidequest.participation.domain;

import it.unina.sidequest.common.domain.DomainRuleException;
import it.unina.sidequest.common.domain.InvalidTransitionException;
import it.unina.sidequest.mission.domain.Mission;
import it.unina.sidequest.mission.domain.Objective;
import it.unina.sidequest.mission.domain.VerificationType;
import it.unina.sidequest.participation.domain.verification.ProofVerifiers;
import it.unina.sidequest.user.domain.User;
import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.springframework.data.domain.AbstractAggregateRoot;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Aggregato partecipazione: un utente che svolge una missione.
 * Contiene il timer autorevole (accettazione e scadenza fissate dal server una sola volta),
 * i progressi sugli obiettivi e il ciclo di vita descritto in {@link ParticipationStatus}.
 * Ogni cambio di stato passa da {@link #transitionTo}, che rifiuta le transizioni non previste.
 */
@Entity
@Table(name = "participations")
public class Participation extends AbstractAggregateRoot<Participation> {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mission_id", nullable = false)
    private Mission mission;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "participant_id", nullable = false)
    private User participant;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ParticipationStatus status;

    @Column(name = "accepted_at", nullable = false, updatable = false)
    private Instant acceptedAt;

    /** Fissata all'accettazione e mai piu' modificata: nessuna richiesta puo' allungarla. */
    @Column(name = "deadline", updatable = false)
    private Instant deadline;

    @Column(name = "closed_at")
    private Instant closedAt;

    @Column(nullable = false)
    private int score;

    @OneToMany(mappedBy = "participation", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ObjectiveProgress> progress = new ArrayList<>();

    @Version
    private long version;

    protected Participation() {
    }

    private Participation(Mission mission, User participant, Instant now) {
        this.mission = mission;
        this.participant = participant;
        this.status = ParticipationStatus.ACCEPTED;
        this.acceptedAt = now;
        this.deadline = mission.timeLimit().map(limit -> TimerCalculator.deadline(now, limit)).orElse(null);
    }

    /**
     * Accetta la missione. Per le missioni segrete qui parte il conto alla rovescia.
     *
     * @param previousAttempts stati delle partecipazioni precedenti dello stesso utente alla missione
     */
    public static Participation accept(Mission mission, User participant,
                                       Collection<ParticipationStatus> previousAttempts, Instant now) {
        Objects.requireNonNull(participant, "participant");
        Objects.requireNonNull(now, "now");
        AcceptancePolicy.check(mission, participant.getId(), previousAttempts);
        return new Participation(mission, participant, now);
    }

    /**
     * Registra l'evento di accettazione. Si chiama dopo il primo salvataggio, quando
     * la partecipazione ha un id; il salvataggio successivo lo pubblica.
     */
    public void markAccepted() {
        registerEvent(ParticipationEvent.of(ParticipationEvent.Kind.ACCEPTED, this, null));
    }

    // ---- Timer ----------------------------------------------------------------------------

    public boolean hasDeadline() {
        return deadline != null;
    }

    /** Tempo residuo calcolato sull'istante del server; vuoto per le missioni senza timer. */
    public Optional<Duration> remaining(Instant now) {
        if (deadline == null) {
            return Optional.empty();
        }
        if (!status.acceptsSubmissions()) {
            return Optional.of(Duration.ZERO);
        }
        return Optional.of(TimerCalculator.remaining(acceptedAt, Duration.between(acceptedAt, deadline), now));
    }

    public boolean isPastDeadline(Instant now) {
        return deadline != null && TimerCalculator.isExpired(acceptedAt, Duration.between(acceptedAt, deadline), now);
    }

    /**
     * Applica la scadenza se e' passata. Va chiamato a ogni lettura e dal job schedulato.
     *
     * @return {@code true} se lo stato e' cambiato
     */
    public boolean applyDeadline(Instant now) {
        if (!status.acceptsSubmissions() || !isPastDeadline(now)) {
            return false;
        }
        Set<Objective> verified = objectivesWith(ProgressStatus.VERIFIED);
        if (ScoreCalculator.allMandatoryVerified(objectives(), verified)) {
            transitionTo(ParticipationStatus.COMPLETED, deadline);
        } else if (ScoreCalculator.anyMandatoryIn(objectives(), objectivesWith(ProgressStatus.PENDING_REVIEW))) {
            transitionTo(ParticipationStatus.AWAITING_REVIEW, deadline);
        } else {
            transitionTo(ParticipationStatus.EXPIRED, deadline);
        }
        return true;
    }

    // ---- Prove ----------------------------------------------------------------------------

    /** Invia una prova per un obiettivo. La verifica immediata e' delegata alla strategia del suo tipo. */
    public ObjectiveProgress submitProof(Objective objective, Proof proof, ProofVerifiers verifiers, Instant now) {
        Objects.requireNonNull(proof, "proof");
        requireObjectiveOfMission(objective);
        if (isPastDeadline(now)) {
            throw new DomainRuleException("DEADLINE_PASSED", "Il tempo per questa missione e' scaduto");
        }
        if (!status.acceptsSubmissions()) {
            throw new DomainRuleException("PARTICIPATION_CLOSED", "Questa partecipazione non accetta piu' prove");
        }
        if (objective.getVerificationType() == VerificationType.AUTO && !proof.hasText()) {
            throw new DomainRuleException("ANSWER_REQUIRED", "Questo obiettivo richiede una risposta testuale");
        }
        ProgressStatus outcome = verifiers.forType(objective.getVerificationType()).verify(objective, proof);
        ObjectiveProgress entry = progressFor(objective).orElseGet(() -> {
            ObjectiveProgress created = new ObjectiveProgress(this, objective);
            progress.add(created);
            return created;
        });
        entry.recordSubmission(proof, outcome, now);
        if (outcome == ProgressStatus.PENDING_REVIEW) {
            registerEvent(ParticipationEvent.of(ParticipationEvent.Kind.PROOF_AWAITING_REVIEW, this, objective.getTitle()));
        }

        if (status == ParticipationStatus.ACCEPTED) {
            transitionTo(ParticipationStatus.IN_PROGRESS, now);
        }
        if (ScoreCalculator.allVerified(objectives(), objectivesWith(ProgressStatus.VERIFIED))) {
            transitionTo(ParticipationStatus.COMPLETED, now);
        }
        return entry;
    }

    /** Decisione dell'autore su una prova REVIEW (il controllo che sia l'autore e' nel service). */
    public ObjectiveProgress review(Objective objective, boolean approved, String note, Instant now) {
        requireObjectiveOfMission(objective);
        if (status != ParticipationStatus.IN_PROGRESS && status != ParticipationStatus.AWAITING_REVIEW) {
            throw new DomainRuleException("PARTICIPATION_CLOSED", "Questa partecipazione e' gia' conclusa");
        }
        ObjectiveProgress entry = progressFor(objective).orElseThrow(() ->
                new DomainRuleException("NOTHING_TO_REVIEW", "Non c'e' una prova in attesa di revisione"));
        entry.recordReview(approved, note, now);
        registerEvent(ParticipationEvent.of(approved ? ParticipationEvent.Kind.PROOF_APPROVED
                : ParticipationEvent.Kind.PROOF_REJECTED, this, objective.getTitle()));

        Set<Objective> verified = objectivesWith(ProgressStatus.VERIFIED);
        if (status == ParticipationStatus.AWAITING_REVIEW) {
            boolean stillPending = ScoreCalculator.anyMandatoryIn(objectives(), objectivesWith(ProgressStatus.PENDING_REVIEW));
            if (!stillPending) {
                transitionTo(ScoreCalculator.allMandatoryVerified(objectives(), verified)
                        ? ParticipationStatus.COMPLETED
                        : ParticipationStatus.EXPIRED, now);
            }
        } else if (ScoreCalculator.allVerified(objectives(), verified)) {
            transitionTo(ParticipationStatus.COMPLETED, now);
        }
        return entry;
    }

    // ---- Esiti ----------------------------------------------------------------------------

    /** Il partecipante chiude la missione dopo aver completato tutti gli obiettivi obbligatori. */
    public void complete(Instant now) {
        if (isPastDeadline(now)) {
            throw new DomainRuleException("DEADLINE_PASSED", "Il tempo per questa missione e' scaduto");
        }
        if (!ScoreCalculator.allMandatoryVerified(objectives(), objectivesWith(ProgressStatus.VERIFIED))) {
            throw new DomainRuleException("MANDATORY_OBJECTIVES_MISSING",
                    "Prima devi completare tutti gli obiettivi obbligatori");
        }
        transitionTo(ParticipationStatus.COMPLETED, now);
    }

    public void abandon(Instant now) {
        transitionTo(ParticipationStatus.ABANDONED, now);
    }

    private void transitionTo(ParticipationStatus target, Instant now) {
        if (!status.canTransitionTo(target)) {
            throw new InvalidTransitionException(status, target);
        }
        this.status = target;
        if (target.isFinal()) {
            this.closedAt = now;
            this.score = target == ParticipationStatus.COMPLETED
                    ? ScoreCalculator.score(objectives(), objectivesWith(ProgressStatus.VERIFIED))
                    : 0;
        }
        if (target != ParticipationStatus.IN_PROGRESS) {
            registerEvent(ParticipationEvent.of(ParticipationEvent.Kind.STATUS_CHANGED, this, null));
        }
    }

    // ---- Supporto -------------------------------------------------------------------------

    private List<Objective> objectives() {
        return mission.getObjectives();
    }

    private void requireObjectiveOfMission(Objective objective) {
        Objects.requireNonNull(objective, "objective");
        if (!objectives().contains(objective)) {
            throw new DomainRuleException("OBJECTIVE_NOT_IN_MISSION", "L'obiettivo non appartiene a questa missione");
        }
    }

    private Optional<ObjectiveProgress> progressFor(Objective objective) {
        return progress.stream().filter(p -> p.getObjective().equals(objective)).findFirst();
    }

    private Set<Objective> objectivesWith(ProgressStatus wanted) {
        return progress.stream()
                .filter(p -> p.getStatus() == wanted)
                .map(ObjectiveProgress::getObjective)
                .collect(Collectors.toSet());
    }

    public boolean isOwnedBy(Long userId) {
        return userId != null && userId.equals(participant.getId());
    }

    public Long getId() { return id; }
    public Mission getMission() { return mission; }
    public User getParticipant() { return participant; }
    public ParticipationStatus getStatus() { return status; }
    public Instant getAcceptedAt() { return acceptedAt; }
    public Instant getDeadline() { return deadline; }
    public Instant getClosedAt() { return closedAt; }
    public int getScore() { return score; }
    public List<ObjectiveProgress> getProgress() { return Collections.unmodifiableList(progress); }
}
