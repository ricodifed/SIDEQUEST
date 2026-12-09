package it.unina.sidequest.exploration.domain;

import it.unina.sidequest.common.domain.DomainRuleException;
import it.unina.sidequest.common.domain.InvalidTransitionException;
import it.unina.sidequest.mission.domain.Mission;
import it.unina.sidequest.user.domain.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static it.unina.sidequest.support.Fixtures.T0;
import static it.unina.sidequest.support.Fixtures.auto;
import static it.unina.sidequest.support.Fixtures.ordinary;
import static it.unina.sidequest.support.Fixtures.published;
import static it.unina.sidequest.support.Fixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PathTest {

    private final User author = user(1);

    private List<Mission> missions(int count) {
        return IntStream.range(0, count)
                .mapToObj(i -> published(user(10 + i), ordinary(List.of(auto("Obiettivo " + i, 5, true, "x")))))
                .toList();
    }

    private Path draft(List<Mission> steps) {
        return Path.draft(author, "Percorso di prova", "Una sequenza di missioni da fare in ordine.", steps, T0);
    }

    @ParameterizedTest(name = "{0} tappe valide")
    @ValueSource(ints = {2, 5, 10})
    void stepCountWithinBoundsIsAccepted(int count) {
        Path path = draft(missions(count));

        assertThat(path.getSteps()).hasSize(count);
        assertThat(path.getSteps()).extracting(s -> s.getPosition()).containsExactlyElementsOf(
                IntStream.range(0, count).boxed().toList());
        assertThat(path.getStatus()).isEqualTo(PathStatus.DRAFT);
    }

    @ParameterizedTest(name = "{0} tappe non valide")
    @ValueSource(ints = {0, 1, 11})
    void stepCountOutOfBoundsIsRejected(int count) {
        assertThatIllegalArgumentException().isThrownBy(() -> draft(missions(count)));
    }

    @Test
    void sameMissionTwiceIsRejected() {
        List<Mission> steps = new ArrayList<>(missions(2));
        steps.add(steps.getFirst());

        assertThatThrownBy(() -> draft(steps)).extracting("code").isEqualTo("PATH_DUPLICATE_MISSION");
    }

    @Test
    void onlyPublishedMissionsCanBeUsedAndMustStillBePublishedAtPublishTime() {
        List<Mission> steps = missions(2);
        Mission draftMission = Mission.draft(user(99), ordinary(List.of(auto("x", 1, true, "x"))), T0);
        assertThatThrownBy(() -> draft(List.of(steps.getFirst(), draftMission)))
                .extracting("code").isEqualTo("PATH_MISSION_NOT_AVAILABLE");

        Path path = draft(steps);
        steps.get(1).archive(T0);
        assertThatThrownBy(() -> path.publish(T0))
                .isInstanceOf(DomainRuleException.class)
                .extracting("code").isEqualTo("PATH_MISSION_NOT_AVAILABLE");
    }

    @Test
    void publishedPathCannotBeEditedAndFollowsItsLifecycle() {
        Path path = draft(missions(2));
        path.update("Nuovo titolo", "Una presentazione aggiornata del percorso.", missions(3), T0);
        assertThat(path.getSteps()).hasSize(3);

        path.publish(T0);
        assertThat(path.getStatus()).isEqualTo(PathStatus.PUBLISHED);
        assertThatThrownBy(() -> path.update("Altro titolo", "Una presentazione aggiornata del percorso.", missions(2), T0))
                .extracting("code").isEqualTo("PATH_NOT_EDITABLE");
        assertThatThrownBy(() -> path.publish(T0)).isInstanceOf(InvalidTransitionException.class);

        path.archive(T0);
        assertThat(path.getStatus()).isEqualTo(PathStatus.ARCHIVED);
        assertThatThrownBy(() -> path.archive(T0)).isInstanceOf(InvalidTransitionException.class);
    }
}
