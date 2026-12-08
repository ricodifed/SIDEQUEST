package it.unina.sidequest.mission.domain;

import it.unina.sidequest.common.domain.DomainRuleException;
import it.unina.sidequest.common.domain.InvalidTransitionException;
import it.unina.sidequest.user.domain.User;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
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
import org.springframework.data.domain.AbstractAggregateRoot;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Aggregato missione: contenuto, obiettivi e ciclo di vita (vedi {@link MissionStatus}).
 * Tutte le modifiche passano dai metodi di questa classe, che controllano stato e regole.
 */
@Entity
@Table(name = "missions")
public class Mission extends AbstractAggregateRoot<Mission> {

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
    private MissionCategory category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MissionMode mode;

    @Column(name = "duration_minutes")
    private Integer durationMinutes;

    @Embedded
    private GeoPoint location;

    @Column(name = "place_name", length = 120)
    private String placeName;

    @Column(length = 1000)
    private String conditions;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MissionStatus status;

    @OneToMany(mappedBy = "mission", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<Objective> objectives = new ArrayList<>();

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

    protected Mission() {
    }

    private Mission(User author, Instant now) {
        this.author = Objects.requireNonNull(author, "author");
        this.status = MissionStatus.DRAFT;
        this.createdAt = Objects.requireNonNull(now, "now");
        this.updatedAt = now;
    }

    /** Nuova missione in bozza. */
    public static Mission draft(User author, MissionContent content, Instant now) {
        Mission mission = new Mission(author, now);
        mission.apply(content);
        return mission;
    }

    /**
     * Modifica il contenuto. Consentita in DRAFT e PUBLISHED, ma solo finche' nessuno
     * ha accettato la missione: chi ha gia' iniziato deve trovare le regole che ha accettato.
     */
    public void update(MissionContent content, boolean hasParticipations, Instant now) {
        if (status == MissionStatus.ARCHIVED) {
            throw new DomainRuleException("MISSION_ARCHIVED", "Una missione archiviata non si puo' modificare");
        }
        if (hasParticipations) {
            throw new DomainRuleException("MISSION_ALREADY_STARTED",
                    "La missione ha gia' dei partecipanti e non si puo' piu' modificare");
        }
        apply(content);
        this.updatedAt = now;
    }

    public void publish(Instant now) {
        transitionTo(MissionStatus.PUBLISHED, now);
        this.publishedAt = now;
    }

    public void archive(Instant now) {
        transitionTo(MissionStatus.ARCHIVED, now);
        this.archivedAt = now;
    }

    private void transitionTo(MissionStatus target, Instant now) {
        if (!status.canTransitionTo(target)) {
            throw new InvalidTransitionException(status, target);
        }
        this.status = target;
        this.updatedAt = now;
        registerEvent(new MissionEvent(id, title, author.getId(), target));
    }

    private void apply(MissionContent content) {
        this.title = content.title();
        this.summary = content.summary();
        this.category = content.category();
        this.mode = content.mode();
        this.durationMinutes = content.durationMinutes();
        this.location = content.location();
        this.placeName = content.placeName();
        this.conditions = content.conditions();
        this.objectives.clear();
        int position = 0;
        for (ObjectiveSpec spec : content.objectives()) {
            this.objectives.add(new Objective(this, position++, spec));
        }
    }

    public boolean isAuthoredBy(Long userId) {
        return userId != null && userId.equals(author.getId());
    }

    public boolean isSecret() {
        return mode == MissionMode.TIMED_SECRET;
    }

    public boolean isOpenForAcceptance() {
        return status == MissionStatus.PUBLISHED;
    }

    /** Durata massima per completarla, presente solo per le missioni segrete. */
    public Optional<Duration> timeLimit() {
        return durationMinutes == null ? Optional.empty() : Optional.of(Duration.ofMinutes(durationMinutes));
    }

    public int maxScore() {
        return objectives.stream().mapToInt(Objective::getPoints).sum();
    }

    public Long getId() { return id; }
    public User getAuthor() { return author; }
    public String getTitle() { return title; }
    public String getSummary() { return summary; }
    public MissionCategory getCategory() { return category; }
    public MissionMode getMode() { return mode; }
    public Integer getDurationMinutes() { return durationMinutes; }
    public GeoPoint getLocation() { return location; }
    public String getPlaceName() { return placeName; }
    public String getConditions() { return conditions; }
    public MissionStatus getStatus() { return status; }
    public List<Objective> getObjectives() { return Collections.unmodifiableList(objectives); }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Instant getPublishedAt() { return publishedAt; }
    public Instant getArchivedAt() { return archivedAt; }
}
