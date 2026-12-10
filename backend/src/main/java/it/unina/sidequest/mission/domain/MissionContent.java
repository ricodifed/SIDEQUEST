package it.unina.sidequest.mission.domain;

import it.unina.sidequest.common.domain.Texts;
import java.util.List;
import java.util.Objects;

/**
 * Tutto cio' che l'autore puo' scrivere di una missione, gia' validato.
 * Le regole incrociate (durata solo per le segrete, almeno un obiettivo obbligatorio)
 * stanno qui, cosi' creazione e modifica non possono divergere.
 */
public record MissionContent(
        String title,
        String summary,
        MissionCategory category,
        MissionMode mode,
        Integer durationMinutes,
        GeoPoint location,
        String placeName,
        String conditions,
        List<ObjectiveSpec> objectives) {

    public static final int MAX_DURATION_MINUTES = 24 * 60;
    public static final int MAX_OBJECTIVES = 20;

    public MissionContent {
        title = Texts.require(title, "title", 3, 100);
        summary = Texts.require(summary, "summary", 10, 500);
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(mode, "mode");
        placeName = Texts.optional(placeName, "placeName", 120);
        conditions = Texts.optional(conditions, "conditions", 1000);
        objectives = List.copyOf(Objects.requireNonNull(objectives, "objectives"));

        if (mode == MissionMode.TIMED_SECRET) {
            if (durationMinutes == null || durationMinutes < 1 || durationMinutes > MAX_DURATION_MINUTES) {
                throw new IllegalArgumentException(
                        "durationMinutes must be between 1 and " + MAX_DURATION_MINUTES + " for secret missions");
            }
        } else if (durationMinutes != null) {
            throw new IllegalArgumentException("durationMinutes is only allowed for secret missions");
        }
        if (objectives.isEmpty() || objectives.size() > MAX_OBJECTIVES) {
            throw new IllegalArgumentException("a mission needs between 1 and " + MAX_OBJECTIVES + " objectives");
        }
        if (objectives.stream().noneMatch(ObjectiveSpec::mandatory)) {
            throw new IllegalArgumentException("a mission needs at least one mandatory objective");
        }
    }
}
