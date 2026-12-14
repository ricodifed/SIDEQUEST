package it.unina.sidequest.mission.domain;

import it.unina.sidequest.common.domain.DomainRuleException;
import it.unina.sidequest.common.domain.InvalidTransitionException;
import it.unina.sidequest.user.domain.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.util.List;

import static it.unina.sidequest.support.Fixtures.T0;
import static it.unina.sidequest.support.Fixtures.auto;
import static it.unina.sidequest.support.Fixtures.ordinary;
import static it.unina.sidequest.support.Fixtures.review;
import static it.unina.sidequest.support.Fixtures.secret;
import static it.unina.sidequest.support.Fixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MissionTest {

    private static final List<ObjectiveSpec> ONE = List.of(auto("Indovinello", 10, true, "napoli"));
    private final User author = user(1);

    @ParameterizedTest(name = "durata {0} minuti valida")
    @ValueSource(ints = {1, 30, 1440})
    void secretDurationWithinBoundsIsAccepted(int minutes) {
        Mission mission = Mission.draft(author, secret(minutes, ONE), T0);

        assertThat(mission.timeLimit()).contains(Duration.ofMinutes(minutes));
        assertThat(mission.isSecret()).isTrue();
    }

    @ParameterizedTest(name = "durata {0} minuti non valida")
    @ValueSource(ints = {-1, 0, 1441})
    void secretDurationOutOfBoundsIsRejected(int minutes) {
        assertThatIllegalArgumentException().isThrownBy(() -> secret(minutes, ONE));
    }

    @Test
    void secretWithoutDurationAndOrdinaryWithDurationAreRejected() {
        assertThatIllegalArgumentException().isThrownBy(() -> new MissionContent("Titolo", "Presentazione valida",
                MissionCategory.CREATIVE, MissionMode.TIMED_SECRET, null, null, null, null, ONE));
        assertThatIllegalArgumentException().isThrownBy(() -> new MissionContent("Titolo", "Presentazione valida",
                MissionCategory.CREATIVE, MissionMode.ORDINARY, 10, null, null, null, ONE));
    }

    @Test
    void missionNeedsAtLeastOneMandatoryObjective() {
        assertThatIllegalArgumentException().isThrownBy(() -> ordinary(List.of(review("facoltativo", 5, false))));
        assertThatIllegalArgumentException().isThrownBy(() -> ordinary(List.of()));
    }

    @ParameterizedTest(name = "lat={0}, lng={1}")
    @CsvSource({"-90.0001, 0", "90.0001, 0", "0, -180.0001", "0, 180.0001", "NaN, 0"})
    void coordinatesOutsideWgs84AreRejected(double lat, double lng) {
        assertThatIllegalArgumentException().isThrownBy(() -> new GeoPoint(lat, lng));
    }

    @Test
    void autoObjectiveNeedsAnswerAndReviewObjectiveMustNotHaveOne() {
        assertThatIllegalArgumentException().isThrownBy(() ->
                new ObjectiveSpec("A", null, 1, true, VerificationType.AUTO, " "));
        assertThatIllegalArgumentException().isThrownBy(() ->
                new ObjectiveSpec("A", null, 1, true, VerificationType.REVIEW, "risposta"));
    }

    @Test
    void draftKeepsObjectivesInOrder() {
        Mission mission = Mission.draft(author, ordinary(List.of(
                auto("primo", 1, true, "a"), review("secondo", 2, false))), T0);

        assertThat(mission.getStatus()).isEqualTo(MissionStatus.DRAFT);
        assertThat(mission.getObjectives()).extracting(Objective::getTitle).containsExactly("primo", "secondo");
        assertThat(mission.getObjectives()).extracting(Objective::getPosition).containsExactly(0, 1);
        assertThat(mission.maxScore()).isEqualTo(3);
        assertThat(mission.isAuthoredBy(1L)).isTrue();
        assertThat(mission.isAuthoredBy(2L)).isFalse();
    }

    @Test
    void lifecycleFollowsDraftPublishedArchived() {
        Mission mission = Mission.draft(author, ordinary(ONE), T0);

        mission.publish(T0.plusSeconds(10));
        assertThat(mission.getStatus()).isEqualTo(MissionStatus.PUBLISHED);
        assertThat(mission.getPublishedAt()).isEqualTo(T0.plusSeconds(10));
        assertThatThrownBy(() -> mission.publish(T0)).isInstanceOf(InvalidTransitionException.class);

        mission.archive(T0.plusSeconds(20));
        assertThat(mission.getStatus()).isEqualTo(MissionStatus.ARCHIVED);
        assertThatThrownBy(() -> mission.archive(T0)).isInstanceOf(InvalidTransitionException.class);
    }

    @Test
    void updateReplacesContentOnlyWithoutParticipations() {
        Mission mission = Mission.draft(author, ordinary(ONE), T0);
        mission.publish(T0);

        mission.update(secret(15, List.of(review("Foto", 50, true))), false, T0.plusSeconds(5));
        assertThat(mission.getObjectives()).extracting(Objective::getTitle).containsExactly("Foto");
        assertThat(mission.timeLimit()).contains(Duration.ofMinutes(15));

        assertThatThrownBy(() -> mission.update(ordinary(ONE), true, T0))
                .isInstanceOf(DomainRuleException.class)
                .extracting("code").isEqualTo("MISSION_ALREADY_STARTED");
    }

    @Test
    void archivedMissionCannotBeEdited() {
        Mission mission = Mission.draft(author, ordinary(ONE), T0);
        mission.archive(T0);

        assertThatThrownBy(() -> mission.update(ordinary(ONE), false, T0))
                .extracting("code").isEqualTo("MISSION_ARCHIVED");
    }
}
