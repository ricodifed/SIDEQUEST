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
        title = Texts.require(title, "Titolo", 3, 100);
        summary = Texts.require(summary, "Presentazione", 10, 500);
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(mode, "mode");
        placeName = Texts.optional(placeName, "Nome del luogo", 120);
        conditions = Texts.optional(conditions, "Condizioni", 1000);
        objectives = List.copyOf(Objects.requireNonNull(objectives, "objectives"));

        if (mode == MissionMode.TIMED_SECRET) {
            if (durationMinutes == null || durationMinutes < 1 || durationMinutes > MAX_DURATION_MINUTES) {
                throw new IllegalArgumentException(
                        "Una missione segreta dura da 1 a " + MAX_DURATION_MINUTES + " minuti");
            }
        } else if (durationMinutes != null) {
            throw new IllegalArgumentException("La durata e' prevista solo per le missioni segrete");
        }
        if (objectives.isEmpty() || objectives.size() > MAX_OBJECTIVES) {
            throw new IllegalArgumentException("Una missione ha da 1 a " + MAX_OBJECTIVES + " obiettivi");
        }
        if (objectives.stream().noneMatch(ObjectiveSpec::mandatory)) {
            throw new IllegalArgumentException("Serve almeno un obiettivo obbligatorio");
        }
    }
}
