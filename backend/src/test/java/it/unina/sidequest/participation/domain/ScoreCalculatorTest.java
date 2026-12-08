package it.unina.sidequest.participation.domain;

import it.unina.sidequest.mission.domain.Mission;
import it.unina.sidequest.mission.domain.Objective;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static it.unina.sidequest.support.Fixtures.T0;
import static it.unina.sidequest.support.Fixtures.auto;
import static it.unina.sidequest.support.Fixtures.ordinary;
import static it.unina.sidequest.support.Fixtures.review;
import static it.unina.sidequest.support.Fixtures.user;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * score(objectives, verified) e allMandatoryVerified(objectives, verified).
 * Missione di riferimento: o0 obbligatorio 10 punti, o1 obbligatorio 0 punti (limite inferiore),
 * o2 facoltativo 1000 punti (limite superiore), o3 facoltativo 5 punti.
 * Classi su verified: vuoto, solo obbligatori, solo facoltativi, tutti, misti.
 */
class ScoreCalculatorTest {

    private final List<Objective> objectives = Mission.draft(user(1), ordinary(List.of(
            auto("o0", 10, true, "a"),
            review("o1", 0, true),
            review("o2", 1000, false),
            auto("o3", 5, false, "b"))), T0).getObjectives();

    private Set<Objective> pick(String indexes) {
        Set<Objective> picked = new HashSet<>();
        if (!indexes.isBlank()) {
            Arrays.stream(indexes.split(";")).mapToInt(Integer::parseInt).forEach(i -> picked.add(objectives.get(i)));
        }
        return picked;
    }

    @ParameterizedTest(name = "verificati [{0}] -> punti {1}, obbligatori completi {2}")
    @CsvSource({
            "'',       0,    false",  // nessuno verificato
            "0,        10,   false",  // un solo obbligatorio
            "0;1,      10,   true",   // tutti gli obbligatori, l'ultimo vale 0 punti
            "2;3,      1005, false",  // solo facoltativi: punti ma non completabile
            "1;2,      1000, false",  // misto senza tutti gli obbligatori
            "0;1;3,    15,   true",
            "0;1;2;3,  1015, true"    // tutti
    })
    void scoreAndCompletionDependOnVerifiedObjectives(String verifiedIndexes, int expectedScore, boolean completable) {
        Set<Objective> verified = pick(verifiedIndexes);

        assertThat(ScoreCalculator.score(objectives, verified)).isEqualTo(expectedScore);
        assertThat(ScoreCalculator.allMandatoryVerified(objectives, verified)).isEqualTo(completable);
    }

    @Test
    void objectivesOfAnotherMissionAreIgnored() {
        Objective foreign = Mission.draft(user(1), ordinary(List.of(auto("x", 999, true, "x"))), T0)
                .getObjectives().getFirst();

        assertThat(ScoreCalculator.score(objectives, Set.of(foreign, objectives.getFirst()))).isEqualTo(10);
    }

    @Test
    void allVerifiedRequiresOptionalObjectivesToo() {
        assertThat(ScoreCalculator.allVerified(objectives, pick("0;1;2"))).isFalse();
        assertThat(ScoreCalculator.allVerified(objectives, pick("0;1;2;3"))).isTrue();
    }
}
