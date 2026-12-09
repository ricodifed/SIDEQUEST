package it.unina.sidequest.exploration.domain;

import it.unina.sidequest.mission.domain.Mission;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Tappa di un percorso: una missione in una posizione. Fa parte dell'aggregato {@link Path}. */
@Entity
@Table(name = "path_steps")
public class PathStep {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "path_id", nullable = false)
    private Path path;

    @Column(nullable = false)
    private int position;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mission_id", nullable = false)
    private Mission mission;

    protected PathStep() {
    }

    PathStep(Path path, int position, Mission mission) {
        this.path = path;
        this.position = position;
        this.mission = mission;
    }

    public Long getId() { return id; }
    public int getPosition() { return position; }
    public Mission getMission() { return mission; }
}
