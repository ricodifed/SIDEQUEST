package it.unina.sidequest.participation.domain;

import it.unina.sidequest.mission.domain.Objective;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Regole di punteggio e completamento (assunzione D6):
 * punteggio = somma dei punti degli obiettivi della missione verificati;
 * completabile quando tutti gli obiettivi obbligatori sono verificati.
 */
public final class ScoreCalculator {

    private ScoreCalculator() {
    }

    /** Obiettivi verificati che non appartengono alla missione vengono ignorati. */
    public static int score(List<Objective> missionObjectives, Set<Objective> verified) {
        Objects.requireNonNull(missionObjectives, "missionObjectives");
        Objects.requireNonNull(verified, "verified");
        return missionObjectives.stream()
                .filter(verified::contains)
                .mapToInt(Objective::getPoints)
                .sum();
    }

    public static boolean allMandatoryVerified(List<Objective> missionObjectives, Set<Objective> verified) {
        Objects.requireNonNull(verified, "verified");
        return mandatory(missionObjectives).allMatch(verified::contains);
    }

    public static boolean allVerified(List<Objective> missionObjectives, Set<Objective> verified) {
        Objects.requireNonNull(verified, "verified");
        return verified.containsAll(missionObjectives);
    }

    static boolean anyMandatoryIn(List<Objective> missionObjectives, Collection<Objective> subset) {
        return mandatory(missionObjectives).anyMatch(subset::contains);
    }

    private static Stream<Objective> mandatory(List<Objective> missionObjectives) {
        Objects.requireNonNull(missionObjectives, "missionObjectives");
        return missionObjectives.stream().filter(Objective::isMandatory);
    }
}
