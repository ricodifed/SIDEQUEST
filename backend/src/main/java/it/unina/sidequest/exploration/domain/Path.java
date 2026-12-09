package it.unina.sidequest.exploration.domain;

import it.unina.sidequest.common.domain.DomainRuleException;
import it.unina.sidequest.common.domain.InvalidTransitionException;
import it.unina.sidequest.mission.domain.Mission;
import it.unina.sidequest.mission.domain.MissionStatus;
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
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Percorso di missioni (R19): sequenza ordinata di missioni pubblicate, composta e pubblicata
 * da un utente. Si modifica solo in bozza; una volta pubblicato l'ordine non cambia, cosi' il
 * progresso di chi lo sta seguendo resta coerente.
 */
@Entity
@Table(name = "paths")
public class Path {

    public static final int MIN_STEPS = 2;
    public static final int MAX_STEPS = 10;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id", nullable = false)
    private User author;

    @Column(nullable = false, length = 100)
    private String title;

    @Column(nullable = false, length = 500)
    private String summary;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PathStatus status;

    @OneToMany(mappedBy = "path", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<PathStep> steps = new ArrayList<>();

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "archived_at")
    private Instant archivedAt;

    @Version
    private long version;

    protected Path() {
    }

    public static Path draft(User author, String title, String summary, List<Mission> missions, Instant now) {
        Path path = new Path();
        path.author = Objects.requireNonNull(author, "author");
        path.status = PathStatus.DRAFT;
        path.createdAt = Objects.requireNonNull(now, "now");
        path.apply(title, summary, missions);
        path.updatedAt = now;
        return path;
    }

    public void update(String title, String summary, List<Mission> missions, Instant now) {
        if (status != PathStatus.DRAFT) {
            throw new DomainRuleException("PATH_NOT_EDITABLE", "Si possono modificare solo i percorsi in bozza");
        }
        apply(title, summary, missions);
        this.updatedAt = now;
    }

    /** Alla pubblicazione tutte le missioni devono essere ancora pubblicate. */
    public void publish(Instant now) {
        requireAllMissionsPublished(steps.stream().map(PathStep::getMission).toList());
        transitionTo(PathStatus.PUBLISHED, now);
        this.publishedAt = now;
    }

    public void archive(Instant now) {
        transitionTo(PathStatus.ARCHIVED, now);
        this.archivedAt = now;
    }

    private void transitionTo(PathStatus target, Instant now) {
        if (!status.canTransitionTo(target)) {
            throw new InvalidTransitionException(status, target);
        }
        this.status = target;
        this.updatedAt = now;
    }

    private void apply(String title, String summary, List<Mission> missions) {
        this.title = requireText(title, "title", 3, 100);
        this.summary = requireText(summary, "summary", 10, 500);
        Objects.requireNonNull(missions, "missions");
        if (missions.size() < MIN_STEPS || missions.size() > MAX_STEPS) {
            throw new IllegalArgumentException("a path needs between " + MIN_STEPS + " and " + MAX_STEPS + " missions");
        }
        Set<Object> seen = new HashSet<>();
        for (Mission mission : missions) {
            // Per id se salvata, per identita' altrimenti (missioni appena create nei test di unita').
            Object key = mission.getId() != null ? mission.getId() : mission;
            if (!seen.add(key)) {
                throw new DomainRuleException("PATH_DUPLICATE_MISSION", "Una missione puo' comparire una sola volta nel percorso");
            }
        }
        requireAllMissionsPublished(missions);
        steps.clear();
        for (int i = 0; i < missions.size(); i++) {
            steps.add(new PathStep(this, i, missions.get(i)));
        }
    }

    private static void requireAllMissionsPublished(List<Mission> missions) {
        if (missions.stream().anyMatch(m -> m.getStatus() != MissionStatus.PUBLISHED)) {
            throw new DomainRuleException("PATH_MISSION_NOT_AVAILABLE",
                    "Un percorso puo' contenere solo missioni pubblicate");
        }
    }

    private static String requireText(String value, String field, int min, int max) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        String trimmed = value.trim();
        if (trimmed.length() < min || trimmed.length() > max) {
            throw new IllegalArgumentException(field + " length must be between " + min + " and " + max);
        }
        return trimmed;
    }

    public boolean isAuthoredBy(Long userId) {
        return userId != null && userId.equals(author.getId());
    }

    public Long getId() { return id; }
    public User getAuthor() { return author; }
    public String getTitle() { return title; }
    public String getSummary() { return summary; }
    public PathStatus getStatus() { return status; }
    public List<PathStep> getSteps() { return Collections.unmodifiableList(steps); }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getPublishedAt() { return publishedAt; }
}
