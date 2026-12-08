package it.unina.sidequest.participation.domain;

import it.unina.sidequest.common.domain.DomainRuleException;
import it.unina.sidequest.mission.domain.Mission;
import it.unina.sidequest.user.domain.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Arrays;
import java.util.List;

import static it.unina.sidequest.support.Fixtures.T0;
import static it.unina.sidequest.support.Fixtures.auto;
import static it.unina.sidequest.support.Fixtures.ordinary;
import static it.unina.sidequest.support.Fixtures.published;
import static it.unina.sidequest.support.Fixtures.secret;
import static it.unina.sidequest.support.Fixtures.user;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * check(mission, userId, previousAttempts). Classi di equivalenza:
 * stato missione (pubblicata / bozza / archiviata), utente (autore / altro),
 * tentativi precedenti (nessuno / attivo / completato / solo chiusi senza successo),
 * modalita' (ordinaria / segreta).
 */
class AcceptancePolicyTest {

    private static final long AUTHOR_ID = 1L;
    private static final long OTHER_ID = 2L;

    private final User author = user(AUTHOR_ID);

    private Mission mission(boolean secretMode) {
        var objectives = List.of(auto("Indovinello", 10, true, "napoli"));
        return published(author, secretMode ? secret(20, objectives) : ordinary(objectives));
    }

    private static List<ParticipationStatus> parse(String statuses) {
        if (statuses == null || statuses.isBlank()) {
            return List.of();
        }
        return Arrays.stream(statuses.split(";")).map(ParticipationStatus::valueOf).toList();
    }

    @ParameterizedTest(name = "secret={0}, previous=[{1}] -> ammessa")
    @CsvSource({
            "false, ''",
            "true,  ''",
            "false, ABANDONED",
            "false, ABANDONED;EXPIRED"
    })
    void validCombinationsAreAccepted(boolean secretMode, String previous) {
        Mission mission = mission(secretMode);

        assertThatCode(() -> AcceptancePolicy.check(mission, OTHER_ID, parse(previous))).doesNotThrowAnyException();
    }

    @ParameterizedTest(name = "secret={0}, user={1}, previous=[{2}] -> {3}")
    @CsvSource({
            "false, 1, '',                OWN_MISSION",
            "true,  1, '',                OWN_MISSION",
            "false, 2, ACCEPTED,          ALREADY_ACTIVE",
            "false, 2, IN_PROGRESS,       ALREADY_ACTIVE",
            "true,  2, AWAITING_REVIEW,   ALREADY_ACTIVE",
            "false, 2, COMPLETED,         ALREADY_COMPLETED",
            "false, 2, ABANDONED;COMPLETED, ALREADY_COMPLETED",
            "true,  2, ABANDONED,         SECRET_ALREADY_ATTEMPTED",
            "true,  2, EXPIRED,           SECRET_ALREADY_ATTEMPTED"
    })
    void invalidCombinationsAreRejectedWithTheirCode(boolean secretMode, long userId, String previous, String code) {
        Mission mission = mission(secretMode);

        assertThatThrownBy(() -> AcceptancePolicy.check(mission, userId, parse(previous)))
                .isInstanceOf(DomainRuleException.class)
                .extracting("code").isEqualTo(code);
    }

    @Test
    void draftMissionIsNotAvailable() {
        Mission draft = Mission.draft(author, ordinary(List.of(auto("A", 1, true, "x"))), T0);

        assertThatThrownBy(() -> AcceptancePolicy.check(draft, OTHER_ID, List.of()))
                .extracting("code").isEqualTo(AcceptancePolicy.MISSION_NOT_AVAILABLE);
    }

    @ParameterizedTest
    @EnumSource(value = ParticipationStatus.class)
    void archivedMissionIsNotAvailableWhateverTheHistory(ParticipationStatus previous) {
        Mission archived = mission(false);
        archived.archive(T0);

        assertThatThrownBy(() -> AcceptancePolicy.check(archived, OTHER_ID, List.of(previous)))
                .extracting("code").isEqualTo(AcceptancePolicy.MISSION_NOT_AVAILABLE);
    }
}
