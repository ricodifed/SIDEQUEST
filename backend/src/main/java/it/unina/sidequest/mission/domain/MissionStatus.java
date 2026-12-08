package it.unina.sidequest.mission.domain;

import java.util.EnumSet;
import java.util.Set;

/**
 * Ciclo di vita di una missione.
 * <pre>
 * DRAFT --publish--> PUBLISHED --archive--> ARCHIVED
 *   \______________archive_______________/
 * </pre>
 * Le transizioni ammesse sono dichiarate qui e solo qui.
 */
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
