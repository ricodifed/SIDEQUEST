package it.unina.sidequest.participation.domain;

import it.unina.sidequest.common.domain.DomainRuleException;
import it.unina.sidequest.common.domain.InvalidTransitionException;
import it.unina.sidequest.mission.domain.Mission;
import it.unina.sidequest.mission.domain.Objective;
import it.unina.sidequest.participation.domain.verification.ProofVerifiers;
import it.unina.sidequest.user.domain.User;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static it.unina.sidequest.support.Fixtures.T0;
import static it.unina.sidequest.support.Fixtures.auto;
import static it.unina.sidequest.support.Fixtures.ordinary;
import static it.unina.sidequest.support.Fixtures.published;
import static it.unina.sidequest.support.Fixtures.review;
import static it.unina.sidequest.support.Fixtures.secret;
import static it.unina.sidequest.support.Fixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Scenari del ciclo di vita di una partecipazione, ognuno legato a un ramo dello statechart. */
class ParticipationTest {

    private static final ProofVerifiers VERIFIERS = ProofVerifiers.defaults();

    private final User author = user(1);
    private final User player = user(2);

    private static Instant at(long seconds) {
        return T0.plusSeconds(seconds);
    }

    @Nested
    class OrdinaryMission {

        private final Mission mission = published(author, ordinary(List.of(
                auto("Indovinello", 10, true, "Vesuvio"),
                review("Foto", 20, false))));
        private final Objective riddle = mission.getObjectives().get(0);
        private final Objective photo = mission.getObjectives().get(1);

        @Test
        void acceptanceHasNoTimer() {
            Participation p = Participation.accept(mission, player, List.of(), T0);

            assertThat(p.getStatus()).isEqualTo(ParticipationStatus.ACCEPTED);
            assertThat(p.hasDeadline()).isFalse();
            assertThat(p.remaining(at(999_999))).isEmpty();
            assertThat(p.applyDeadline(at(999_999))).isFalse();
        }

        @Test
        void wrongAutoAnswerIsRejectedAndCanBeRetried() {
            Participation p = Participation.accept(mission, player, List.of(), T0);

            ObjectiveProgress first = p.submitProof(riddle, new Proof("Etna", null), VERIFIERS, at(10));
            assertThat(first.getStatus()).isEqualTo(ProgressStatus.REJECTED);
            assertThat(p.getStatus()).isEqualTo(ParticipationStatus.IN_PROGRESS);

            ObjectiveProgress second = p.submitProof(riddle, new Proof("  vesuvio ", null), VERIFIERS, at(20));
            assertThat(second.getStatus()).isEqualTo(ProgressStatus.VERIFIED);
            assertThat(second.getAttempts()).isEqualTo(2);
        }

        @Test
        void participantCompletesAfterMandatoryObjectivesWithPartialScore() {
            Participation p = Participation.accept(mission, player, List.of(), T0);
            assertThatThrownBy(() -> p.complete(at(5)))
                    .extracting("code").isEqualTo("MANDATORY_OBJECTIVES_MISSING");

            p.submitProof(riddle, new Proof("vesuvio", null), VERIFIERS, at(10));
            p.complete(at(20));

            assertThat(p.getStatus()).isEqualTo(ParticipationStatus.COMPLETED);
            assertThat(p.getScore()).isEqualTo(10);
            assertThat(p.getClosedAt()).isEqualTo(at(20));
        }

        @Test
        void reviewApprovalOfLastObjectiveCompletesAutomaticallyWithFullScore() {
            Participation p = Participation.accept(mission, player, List.of(), T0);
            p.submitProof(riddle, new Proof("vesuvio", null), VERIFIERS, at(10));
            ObjectiveProgress pending = p.submitProof(photo, new Proof(null, "img-1.jpg"), VERIFIERS, at(20));
            assertThat(pending.getStatus()).isEqualTo(ProgressStatus.PENDING_REVIEW);

            p.review(photo, true, "Bella foto", at(30));

            assertThat(p.getStatus()).isEqualTo(ParticipationStatus.COMPLETED);
            assertThat(p.getScore()).isEqualTo(30);
        }

        @Test
        void autoObjectiveRequiresText() {
            Participation p = Participation.accept(mission, player, List.of(), T0);

            assertThatThrownBy(() -> p.submitProof(riddle, new Proof(null, "img.jpg"), VERIFIERS, at(1)))
                    .extracting("code").isEqualTo("ANSWER_REQUIRED");
        }

        @Test
        void objectiveOfAnotherMissionIsRefused() {
            Participation p = Participation.accept(mission, player, List.of(), T0);
            Objective foreign = published(author, ordinary(List.of(auto("x", 1, true, "x")))).getObjectives().getFirst();

            assertThatThrownBy(() -> p.submitProof(foreign, new Proof("x", null), VERIFIERS, at(1)))
                    .extracting("code").isEqualTo("OBJECTIVE_NOT_IN_MISSION");
        }

        @Test
        void abandonedParticipationScoresZeroAndIsFinal() {
            Participation p = Participation.accept(mission, player, List.of(), T0);
            p.submitProof(riddle, new Proof("vesuvio", null), VERIFIERS, at(10));

            p.abandon(at(20));

            assertThat(p.getStatus()).isEqualTo(ParticipationStatus.ABANDONED);
            assertThat(p.getScore()).isZero();
            assertThatThrownBy(() -> p.abandon(at(30))).isInstanceOf(InvalidTransitionException.class);
            assertThatThrownBy(() -> p.submitProof(photo, new Proof("x", null), VERIFIERS, at(30)))
                    .extracting("code").isEqualTo("PARTICIPATION_CLOSED");
        }
    }

    @Nested
    class SecretTimedMission {

        private final Mission mission = published(author, secret(30, List.of(
                auto("Parola", 10, true, "segreto"),
                review("Foto", 20, true),
                review("Bonus", 5, false))));
        private final Objective word = mission.getObjectives().get(0);
        private final Objective photo = mission.getObjectives().get(1);
        private final Objective bonus = mission.getObjectives().get(2);

        @Test
        void acceptanceFixesTheDeadlineOnce() {
            Participation p = Participation.accept(mission, player, List.of(), T0);

            assertThat(p.getDeadline()).isEqualTo(T0.plus(Duration.ofMinutes(30)));
            assertThat(p.remaining(at(600))).contains(Duration.ofMinutes(20));
            assertThat(p.remaining(at(1800))).contains(Duration.ZERO);
        }

        @Test
        void proofAtTheExactDeadlineIsRefused() {
            Participation p = Participation.accept(mission, player, List.of(), T0);
            p.submitProof(word, new Proof("segreto", null), VERIFIERS, at(1799));

            assertThatThrownBy(() -> p.submitProof(photo, new Proof(null, "f.jpg"), VERIFIERS, at(1800)))
                    .isInstanceOf(DomainRuleException.class)
                    .extracting("code").isEqualTo("DEADLINE_PASSED");
        }

        @Test
        void deadlineWithoutProgressExpires() {
            Participation p = Participation.accept(mission, player, List.of(), T0);

            assertThat(p.applyDeadline(at(1799))).isFalse();
            assertThat(p.applyDeadline(at(1800))).isTrue();

            assertThat(p.getStatus()).isEqualTo(ParticipationStatus.EXPIRED);
            assertThat(p.getClosedAt()).isEqualTo(p.getDeadline());
            assertThat(p.getScore()).isZero();
        }

        @Test
        void deadlineWithMandatoryProofUnderReviewWaitsForTheAuthor() {
            Participation p = Participation.accept(mission, player, List.of(), T0);
            p.submitProof(word, new Proof("segreto", null), VERIFIERS, at(60));
            p.submitProof(photo, new Proof("eccola", "f.jpg"), VERIFIERS, at(120));

            p.applyDeadline(at(1800));
            assertThat(p.getStatus()).isEqualTo(ParticipationStatus.AWAITING_REVIEW);

            p.review(photo, true, null, at(4000));
            assertThat(p.getStatus()).isEqualTo(ParticipationStatus.COMPLETED);
            assertThat(p.getScore()).isEqualTo(30);
        }

        @Test
        void rejectionWhileAwaitingReviewExpires() {
            Participation p = Participation.accept(mission, player, List.of(), T0);
            p.submitProof(word, new Proof("segreto", null), VERIFIERS, at(60));
            p.submitProof(photo, new Proof(null, "f.jpg"), VERIFIERS, at(120));
            p.applyDeadline(at(1800));

            p.review(photo, false, "Non si vede il monumento", at(4000));

            assertThat(p.getStatus()).isEqualTo(ParticipationStatus.EXPIRED);
            assertThat(p.getScore()).isZero();
        }

        @Test
        void deadlineWithAllMandatoryVerifiedCompletes() {
            Participation p = Participation.accept(mission, player, List.of(), T0);
            p.submitProof(word, new Proof("segreto", null), VERIFIERS, at(60));
            p.submitProof(photo, new Proof(null, "f.jpg"), VERIFIERS, at(120));
            p.review(photo, true, null, at(300));
            p.submitProof(bonus, new Proof(null, "b.jpg"), VERIFIERS, at(400));

            p.applyDeadline(at(1800));

            assertThat(p.getStatus()).isEqualTo(ParticipationStatus.COMPLETED);
            assertThat(p.getScore()).isEqualTo(30);
            assertThat(p.getClosedAt()).isEqualTo(p.getDeadline());
        }

        @Test
        void pendingProofCannotBeResubmitted() {
            Participation p = Participation.accept(mission, player, List.of(), T0);
            p.submitProof(photo, new Proof(null, "f.jpg"), VERIFIERS, at(60));

            assertThatThrownBy(() -> p.submitProof(photo, new Proof(null, "g.jpg"), VERIFIERS, at(70)))
                    .extracting("code").isEqualTo("PROOF_UNDER_REVIEW");
        }
    }
}
