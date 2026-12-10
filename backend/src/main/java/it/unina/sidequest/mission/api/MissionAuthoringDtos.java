package it.unina.sidequest.mission.api;

import it.unina.sidequest.mission.domain.GeoPoint;
import it.unina.sidequest.mission.domain.Mission;
import it.unina.sidequest.mission.domain.MissionCategory;
import it.unina.sidequest.mission.domain.MissionContent;
import it.unina.sidequest.mission.domain.MissionMode;
import it.unina.sidequest.mission.domain.MissionStatus;
import it.unina.sidequest.mission.domain.Objective;
import it.unina.sidequest.mission.domain.ObjectiveSpec;
import it.unina.sidequest.mission.domain.VerificationType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

/**
 * DTO per l'autore di una missione (R02). Sono gli unici che contengono gli obiettivi
 * completi di risposta attesa: si restituiscono solo all'autore, mai in liste pubbliche.
 */
public final class MissionAuthoringDtos {

    private MissionAuthoringDtos() {
    }

    public record LocationDto(
            @NotNull @DecimalMin("-90") @DecimalMax("90") Double latitude,
            @NotNull @DecimalMin("-180") @DecimalMax("180") Double longitude) {

        /** Luogo di una missione, null se non ce l'ha. */
        public static LocationDto of(Mission m) {
            GeoPoint point = m.getLocation();
            return point == null ? null : new LocationDto(point.getLatitude(), point.getLongitude());
        }
    }

    public record ObjectiveRequest(
            @NotBlank @Size(max = 100) String title,
            @Size(max = 1000) String description,
            @NotNull @Min(0) @Max(ObjectiveSpec.MAX_POINTS) Integer points,
            boolean mandatory,
            @NotNull VerificationType verificationType,
            @Size(max = 200) String expectedAnswer) {

        ObjectiveSpec toSpec() {
            return new ObjectiveSpec(title, description, points, mandatory, verificationType, expectedAnswer);
        }
    }

    /**
     * Le regole che incrociano piu' campi (durata solo per le segrete, risposta solo per AUTO,
     * almeno un obiettivo obbligatorio) le applica {@link MissionContent}: un errore diventa 400.
     */
    public record MissionRequest(
            @NotBlank @Size(min = 3, max = 100) String title,
            @NotBlank @Size(min = 10, max = 500) String summary,
            @NotNull MissionCategory category,
            @NotNull MissionMode mode,
            @Min(1) @Max(MissionContent.MAX_DURATION_MINUTES) Integer durationMinutes,
            @Valid LocationDto location,
            @Size(max = 120) String placeName,
            @Size(max = 1000) String conditions,
            @NotNull @Size(min = 1, max = MissionContent.MAX_OBJECTIVES) List<@Valid @NotNull ObjectiveRequest> objectives) {

        public MissionContent toContent() {
            GeoPoint point = location == null ? null : new GeoPoint(location.latitude(), location.longitude());
            return new MissionContent(title, summary, category, mode, durationMinutes, point, placeName, conditions,
                    objectives.stream().map(ObjectiveRequest::toSpec).toList());
        }
    }

    public record AuthorObjectiveView(Long id, int position, String title, String description, int points,
                                      boolean mandatory, VerificationType verificationType, String expectedAnswer) {
        static AuthorObjectiveView of(Objective o) {
            return new AuthorObjectiveView(o.getId(), o.getPosition(), o.getTitle(), o.getDescription(),
                    o.getPoints(), o.isMandatory(), o.getVerificationType(), o.getExpectedAnswer());
        }
    }

    /**
     * Vista completa per l'autore.
     *
     * @param editable falso se qualcuno ha gia' accettato la missione o se e' archiviata
     */
    public record AuthorMissionView(Long id, String title, String summary, MissionCategory category,
                                    MissionMode mode, Integer durationMinutes, LocationDto location,
                                    String placeName, String conditions, MissionStatus status,
                                    List<AuthorObjectiveView> objectives, boolean editable,
                                    long participantsCount, Instant createdAt, Instant updatedAt,
                                    Instant publishedAt) {

        public static AuthorMissionView of(Mission m, long participantsCount) {
            boolean editable = m.getStatus() != MissionStatus.ARCHIVED && participantsCount == 0;
            return new AuthorMissionView(m.getId(), m.getTitle(), m.getSummary(), m.getCategory(), m.getMode(),
                    m.getDurationMinutes(), LocationDto.of(m), m.getPlaceName(), m.getConditions(), m.getStatus(),
                    m.getObjectives().stream().map(AuthorObjectiveView::of).toList(), editable,
                    participantsCount, m.getCreatedAt(), m.getUpdatedAt(), m.getPublishedAt());
        }
    }

    /** Riga dell'elenco "le mie missioni". */
    public record AuthorMissionSummary(Long id, String title, MissionCategory category, MissionMode mode,
                                       MissionStatus status, int objectivesCount, long participantsCount,
                                       Instant createdAt, Instant publishedAt) {
        public static AuthorMissionSummary of(Mission m, long participantsCount) {
            return new AuthorMissionSummary(m.getId(), m.getTitle(), m.getCategory(), m.getMode(), m.getStatus(),
                    m.getObjectives().size(), participantsCount, m.getCreatedAt(), m.getPublishedAt());
        }
    }
}
