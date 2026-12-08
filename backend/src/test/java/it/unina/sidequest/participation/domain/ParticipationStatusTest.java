package it.unina.sidequest.participation.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static it.unina.sidequest.participation.domain.ParticipationStatus.*;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * canTransitionTo(from, to): copertura completa della matrice 6x6 degli stati.
 * Ogni coppia appartiene a una delle due classi (transizione ammessa / non ammessa),
 * confrontata con lo statechart di riferimento scritto qui sotto.
 */
class ParticipationStatusTest {

    private static final Map<ParticipationStatus, Set<ParticipationStatus>> STATECHART = Map.of(
            ACCEPTED, EnumSet.of(IN_PROGRESS, ABANDONED, EXPIRED),
            IN_PROGRESS, EnumSet.of(COMPLETED, ABANDONED, EXPIRED, AWAITING_REVIEW),
            AWAITING_REVIEW, EnumSet.of(COMPLETED, EXPIRED),
            COMPLETED, EnumSet.noneOf(ParticipationStatus.class),
            ABANDONED, EnumSet.noneOf(ParticipationStatus.class),
            EXPIRED, EnumSet.noneOf(ParticipationStatus.class));

    static Stream<Arguments> allPairs() {
        return Stream.of(values()).flatMap(from -> Stream.of(values()).map(to -> Arguments.of(from, to)));
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @MethodSource("allPairs")
    void transitionMatrixMatchesStatechart(ParticipationStatus from, ParticipationStatus to) {
        assertThat(from.canTransitionTo(to)).isEqualTo(STATECHART.get(from).contains(to));
    }

    @ParameterizedTest
    @EnumSource(ParticipationStatus.class)
    void nullTargetIsNeverAllowed(ParticipationStatus from) {
        assertThat(from.canTransitionTo(null)).isFalse();
    }

    @Test
    void finalActiveAndSubmissionStatesArePartitionedAsDocumented() {
        assertThat(EnumSet.allOf(ParticipationStatus.class).stream().filter(ParticipationStatus::isFinal))
                .containsExactlyInAnyOrder(COMPLETED, ABANDONED, EXPIRED);
        assertThat(ParticipationStatus.ACTIVE).containsExactlyInAnyOrder(ACCEPTED, IN_PROGRESS, AWAITING_REVIEW);
        assertThat(EnumSet.allOf(ParticipationStatus.class).stream().filter(ParticipationStatus::acceptsSubmissions))
                .containsExactlyInAnyOrder(ACCEPTED, IN_PROGRESS);
    }
}
