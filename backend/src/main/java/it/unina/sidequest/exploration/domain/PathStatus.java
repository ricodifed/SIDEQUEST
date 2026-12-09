package it.unina.sidequest.exploration.domain;

import java.util.EnumSet;
import java.util.Set;

/** Ciclo di vita di un percorso: DRAFT -> PUBLISHED -> ARCHIVED (anche DRAFT -> ARCHIVED). */
public enum PathStatus {
    DRAFT,
    PUBLISHED,
    ARCHIVED;

    public Set<PathStatus> allowedNext() {
        return switch (this) {
            case DRAFT -> EnumSet.of(PUBLISHED, ARCHIVED);
            case PUBLISHED -> EnumSet.of(ARCHIVED);
            case ARCHIVED -> EnumSet.noneOf(PathStatus.class);
        };
    }

    public boolean canTransitionTo(PathStatus target) {
        return allowedNext().contains(target);
    }
}
