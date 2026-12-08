package it.unina.sidequest.mission.domain;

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

/**
 * Obiettivo di una missione. Fa parte dell'aggregato Mission: si crea e si sostituisce
 * solo attraverso la missione. La risposta attesa non deve mai finire in un DTO.
 */
@Entity
@Table(name = "objectives")
public class Objective {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mission_id", nullable = false)
    private Mission mission;

    @Column(nullable = false)
    private int position;

    @Column(nullable = false, length = 100)
    private String title;

    @Column(length = 1000)
    private String description;

    @Column(nullable = false)
    private int points;

    @Column(nullable = false)
    private boolean mandatory;

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_type", nullable = false, length = 10)
    private VerificationType verificationType;

    @Column(name = "expected_answer", length = 200)
    private String expectedAnswer;

    protected Objective() {
    }

    Objective(Mission mission, int position, ObjectiveSpec spec) {
        this.mission = mission;
        this.position = position;
        this.title = spec.title();
        this.description = spec.description();
        this.points = spec.points();
        this.mandatory = spec.mandatory();
        this.verificationType = spec.verificationType();
        this.expectedAnswer = spec.expectedAnswer();
    }

    public Long getId() { return id; }
    public Mission getMission() { return mission; }
    public int getPosition() { return position; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public int getPoints() { return points; }
    public boolean isMandatory() { return mandatory; }
    public VerificationType getVerificationType() { return verificationType; }

    /** Solo per i verificatori lato server. */
    public String getExpectedAnswer() { return expectedAnswer; }

    /**
     * Uguaglianza per id una volta persistito, per identita' prima. Usa {@code getId()}
     * e {@code instanceof} cosi' funziona anche con i proxy lazy di Hibernate.
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        return o instanceof Objective other && id != null && id.equals(other.getId());
    }

    @Override
    public int hashCode() {
        return Objective.class.hashCode();
    }
}
