package it.unina.sidequest.participation.api;

import it.unina.sidequest.mission.domain.Mission;
import it.unina.sidequest.participation.api.ParticipationDtos.ParticipationSummary;
import it.unina.sidequest.participation.domain.Participation;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static it.unina.sidequest.support.Fixtures.T0;
import static it.unina.sidequest.support.Fixtures.auto;
import static it.unina.sidequest.support.Fixtures.published;
import static it.unina.sidequest.support.Fixtures.secret;
import static it.unina.sidequest.support.Fixtures.user;
import static org.assertj.core.api.Assertions.assertThat;

class ParticipationDtosTest {

    /** Per eccesso: il conto alla rovescia del client non deve arrivare a zero prima della vera scadenza. */
    @ParameterizedTest(name = "dopo {0} ms restano {1} s")
    @CsvSource({"0, 60", "1, 60", "999, 60", "1000, 59", "59001, 1", "59999, 1", "60000, 0", "60001, 0"})
    void remainingSecondsAreRoundedUp(long elapsedMillis, long expectedSeconds) {
        Mission mission = published(user(1), secret(1, List.of(auto("Indovinello", 10, true, "Vesuvio"))));
        Participation participation = Participation.accept(mission, user(2), List.of(), T0);

        assertThat(ParticipationSummary.of(participation, T0.plusMillis(elapsedMillis)).remainingSeconds())
                .isEqualTo(expectedSeconds);
    }
}
