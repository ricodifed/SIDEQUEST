package it.unina.sidequest.explore.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import it.unina.sidequest.mission.api.MissionAuthoringDtos.LocationDto;
import it.unina.sidequest.mission.domain.Mission;
import it.unina.sidequest.mission.domain.MissionCategory;
import it.unina.sidequest.mission.domain.MissionMode;
import it.unina.sidequest.mission.domain.Objective;
import it.unina.sidequest.mission.domain.VerificationType;

import java.time.Instant;
import java.util.List;

/**
 * DTO pubblici del catalogo (R03). Regola di sicurezza: nessuno di questi tipi ha un campo
 * per la risposta attesa, e per le missioni segrete la lista degli obiettivi non viene
 * mai valorizzata. Gli obiettivi di una segreta si leggono solo dalla partecipazione (R04).
 */
public final class ExploreDtos {

    private ExploreDtos() {
    }

    /** Situazione della missione per chi sta guardando. */
    public enum Availability {
        /** Si puo' accettare (per gli anonimi: dopo l'accesso). */
        AVAILABLE,
        /** L'hai creata tu. */
        OWN,
        /** Hai una partecipazione in corso. */
        IN_PROGRESS,
        /** L'hai gia' completata. */
        COMPLETED,
        /** Missione segreta gia' tentata: gli obiettivi ti sono gia' stati svelati. */
        ALREADY_ATTEMPTED
    }

    public record ViewerState(Availability availability, Long participationId) {
    }

    public record MissionCard(Long id, String title, String summary, MissionCategory category, MissionMode mode,
                              Integer durationMinutes, LocationDto location, String placeName,
                              String authorNickname, Instant publishedAt, Availability availability) {
        public static MissionCard of(Mission m, ViewerState viewer) {
            return new MissionCard(m.getId(), m.getTitle(), m.getSummary(), m.getCategory(), m.getMode(),
                    m.getDurationMinutes(), locationOf(m), m.getPlaceName(), m.getAuthor().getNickname(),
                    m.getPublishedAt(), viewer.availability());
        }
    }

    /** Punto sulla mappa: solo cio' che serve al marker e al popup. */
    public record MapPoint(Long id, String title, MissionCategory category, MissionMode mode,
                           double latitude, double longitude, Availability availability) {
        public static MapPoint of(Mission m, ViewerState viewer) {
            return new MapPoint(m.getId(), m.getTitle(), m.getCategory(), m.getMode(),
                    m.getLocation().getLatitude(), m.getLocation().getLongitude(), viewer.availability());
        }
    }

    /** Obiettivo visibile prima dell'accettazione (solo missioni ordinarie): senza risposta attesa. */
    public record PublicObjective(int position, String title, String description, int points,
                                  boolean mandatory, VerificationType verificationType) {
        static PublicObjective of(Objective o) {
            return new PublicObjective(o.getPosition(), o.getTitle(), o.getDescription(), o.getPoints(),
                    o.isMandatory(), o.getVerificationType());
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record MissionDetail(Long id, String title, String summary, MissionCategory category, MissionMode mode,
                                Integer durationMinutes, LocationDto location, String placeName,
                                String conditions, String authorNickname, Instant publishedAt,
                                int objectivesCount, int maxScore,
                                List<PublicObjective> objectives,
                                Availability availability, Long participationId) {

        public static MissionDetail of(Mission m, ViewerState viewer) {
            List<PublicObjective> visible = m.isSecret()
                    ? null
                    : m.getObjectives().stream().map(PublicObjective::of).toList();
            return new MissionDetail(m.getId(), m.getTitle(), m.getSummary(), m.getCategory(), m.getMode(),
                    m.getDurationMinutes(), locationOf(m), m.getPlaceName(), m.getConditions(),
                    m.getAuthor().getNickname(), m.getPublishedAt(), m.getObjectives().size(), m.maxScore(),
                    visible, viewer.availability(), viewer.participationId());
        }
    }

    private static LocationDto locationOf(Mission m) {
        return m.getLocation() == null ? null
                : new LocationDto(m.getLocation().getLatitude(), m.getLocation().getLongitude());
    }
}
