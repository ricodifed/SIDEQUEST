package it.unina.sidequest.exploration.api;

import it.unina.sidequest.explore.api.ExploreDtos.MissionCard;
import it.unina.sidequest.exploration.domain.PathProgress.StepState;
import it.unina.sidequest.exploration.domain.PathStatus;
import it.unina.sidequest.mission.domain.MissionCategory;
import it.unina.sidequest.mission.domain.MissionMode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

/** DTO del pacchetto E: percorsi (R19) e missioni vicine (R20). */
public final class ExplorationDtos {

    private ExplorationDtos() {
    }

    public record PathRequest(
            @NotBlank @Size(min = 3, max = 100) String title,
            @NotBlank @Size(min = 10, max = 500) String summary,
            @NotNull @Size(min = 2, max = 10) List<@NotNull Long> missionIds) {
    }

    public record PathSummary(Long id, String title, String summary, String authorNickname, PathStatus status,
                              int stepsCount, Instant publishedAt) {
    }

    /** Tappa di un percorso: solo dati pubblici della missione (mai gli obiettivi delle segrete). */
    public record PathStepView(int position, Long missionId, String missionTitle, MissionCategory category,
                               MissionMode mode, Integer durationMinutes, String placeName, boolean missionAvailable,
                               StepState state, Long participationId) {
    }

    /** Dettaglio con il progresso di chi guarda. */
    public record PathDetail(Long id, String title, String summary, String authorNickname, PathStatus status,
                             boolean own, Instant publishedAt, List<PathStepView> steps, int completedSteps,
                             int countableSteps, int percent, Integer nextStep, boolean pathCompleted,
                             boolean blocked) {
    }

    public record NearbyMission(MissionCard mission, double distanceKm) {
    }

    public record NearbyResult(double latitude, double longitude, double radiusKm, List<NearbyMission> items) {
    }
}
