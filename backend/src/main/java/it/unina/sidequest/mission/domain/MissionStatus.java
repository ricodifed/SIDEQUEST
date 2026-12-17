package it.unina.sidequest.mission.domain;

import java.util.EnumSet;
import java.util.Set;

/** Ciclo di vita di una missione. */
public enum MissionStatus {
    DRAFT,
    PUBLISHED,
    ARCHIVED;

    public Set<MissionStatus> allowedNext() {
        return switch (this) {
            case DRAFT -> EnumSet.of(PUBLISHED, ARCHIVED);
            case PUBLISHED -> EnumSet.of(ARCHIVED);
            case ARCHIVED -> EnumSet.noneOf(MissionStatus.class);
        };
    }

    public boolean canTransitionTo(MissionStatus target) {
        return allowedNext().contains(target);
    }
}
