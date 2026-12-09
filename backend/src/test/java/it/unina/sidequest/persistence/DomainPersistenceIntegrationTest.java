package it.unina.sidequest.persistence;

import it.unina.sidequest.mission.domain.GeoPoint;
import it.unina.sidequest.mission.domain.Mission;
import it.unina.sidequest.mission.domain.MissionCategory;
import it.unina.sidequest.mission.domain.MissionContent;
import it.unina.sidequest.mission.domain.MissionMode;
import it.unina.sidequest.mission.repository.MissionRepository;
import it.unina.sidequest.notification.domain.Notification;
import it.unina.sidequest.notification.domain.NotificationType;
import it.unina.sidequest.notification.repository.NotificationRepository;
import it.unina.sidequest.participation.domain.Participation;
import it.unina.sidequest.participation.domain.ParticipationStatus;
import it.unina.sidequest.participation.domain.ProgressStatus;
import it.unina.sidequest.participation.domain.Proof;
import it.unina.sidequest.participation.domain.verification.ProofVerifiers;
import it.unina.sidequest.participation.repository.ParticipationRepository;
import it.unina.sidequest.support.PostgresTestcontainersConfig;
import it.unina.sidequest.user.domain.Role;
import it.unina.sidequest.user.domain.User;
import it.unina.sidequest.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;

import java.time.Instant;
import java.util.List;

import static it.unina.sidequest.support.Fixtures.auto;
import static it.unina.sidequest.support.Fixtures.review;
import static it.unina.sidequest.support.Fixtures.secret;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Mapping JPA contro lo schema Flyway reale (ddl-auto=validate) e vincoli del database.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresTestcontainersConfig.class)
class DomainPersistenceIntegrationTest {

    private static final Instant T0 = Instant.parse("2026-12-08T10:00:00Z");

    @Autowired private UserRepository users;
    @Autowired private MissionRepository missions;
    @Autowired private ParticipationRepository participations;
    @Autowired private NotificationRepository notifications;
    @Autowired private EntityManager em;

    private User author;
    private User player;

    @BeforeEach
    void setUp() {
        author = users.save(new User("author@test.it", "autore", "hash", Role.USER, T0));
        player = users.save(new User("player@test.it", "giocatore", "hash", Role.USER, T0));
    }

    private Mission savedSecretMission() {
        MissionContent content = new MissionContent("Foto al porto", "Scatta tre foto del porto in trenta minuti.",
                MissionCategory.PHOTOGRAPHY, MissionMode.TIMED_SECRET, 30, new GeoPoint(40.8359, 14.2488),
                "Molo Beverello", "Serve uno smartphone", List.of(
                        auto("Nome del traghetto", 10, true, "Partenope"),
                        review("Foto del faro", 20, false)));
        Mission mission = Mission.draft(author, content, T0);
        mission.publish(T0);
        return missions.saveAndFlush(mission);
    }

    @Test
    void missionAggregateRoundTripsWithOrderedObjectivesAndLocation() {
        Long id = savedSecretMission().getId();
        em.clear();

        Mission loaded = missions.findById(id).orElseThrow();
        assertThat(loaded.getObjectives()).extracting("title").containsExactly("Nome del traghetto", "Foto del faro");
        assertThat(loaded.getObjectives().getFirst().getExpectedAnswer()).isEqualTo("Partenope");
        assertThat(loaded.getLocation().getLatitude()).isEqualTo(40.8359);
        assertThat(loaded.isAuthoredBy(author.getId())).isTrue();
    }

    @Test
    void updateReplacesObjectivesInTheDatabase() {
        Mission mission = savedSecretMission();

        mission.update(secret(10, List.of(review("Nuovo obiettivo", 5, true))), false, T0.plusSeconds(60));
        missions.saveAndFlush(mission);
        em.clear();

        assertThat(missions.findById(mission.getId()).orElseThrow().getObjectives())
                .extracting("title").containsExactly("Nuovo obiettivo");
    }

    @Test
    void participationWithProgressRoundTripsAndKeepsTheServerDeadline() {
        Mission mission = savedSecretMission();
        Participation p = Participation.accept(mission, player, List.of(), T0);
        p.submitProof(mission.getObjectives().getFirst(), new Proof("partenope", null),
                ProofVerifiers.defaults(), T0.plusSeconds(30));
        Long id = participations.saveAndFlush(p).getId();
        em.clear();

        Participation loaded = participations.findById(id).orElseThrow();
        assertThat(loaded.getStatus()).isEqualTo(ParticipationStatus.IN_PROGRESS);
        assertThat(loaded.getDeadline()).isEqualTo(T0.plusSeconds(1800));
        assertThat(loaded.getProgress()).singleElement()
                .extracting("status").isEqualTo(ProgressStatus.VERIFIED);
        assertThat(participations.findStatusesByMissionAndParticipant(mission.getId(), player.getId()))
                .containsExactly(ParticipationStatus.IN_PROGRESS);
        assertThat(participations.countByMissionId(mission.getId())).isEqualTo(1);
    }

    @Test
    void databaseRejectsASecondActiveParticipationEvenIfTheDomainCheckIsBypassed() {
        Mission mission = savedSecretMission();
        participations.saveAndFlush(Participation.accept(mission, player, List.of(), T0));

        // Simula una richiesta concorrente che ha letto "nessun tentativo" prima del primo salvataggio.
        Participation concurrent = Participation.accept(mission, player, List.of(), T0.plusSeconds(1));

        assertThatThrownBy(() -> participations.saveAndFlush(concurrent))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void openParticipationsPastDeadlineAreFoundForTheScheduledJob() {
        Mission mission = savedSecretMission();
        participations.saveAndFlush(Participation.accept(mission, player, List.of(), T0));

        assertThat(participations.findOpenPastDeadline(T0.plusSeconds(1799),
                List.of(ParticipationStatus.ACCEPTED, ParticipationStatus.IN_PROGRESS))).isEmpty();
        assertThat(participations.findOpenPastDeadline(T0.plusSeconds(1800),
                List.of(ParticipationStatus.ACCEPTED, ParticipationStatus.IN_PROGRESS))).hasSize(1);
    }

    @Test
    void notificationsArePersistedNewestFirstWithUnreadCount() {
        Notification older = new Notification(author, NotificationType.MISSION_ACCEPTED, "Primo", 1L, null, T0);
        Notification newer = new Notification(author, NotificationType.PROOF_SUBMITTED, "Secondo", 1L, 2L,
                T0.plusSeconds(5));
        notifications.saveAll(List.of(older, newer));
        older.markRead(T0.plusSeconds(10));
        notifications.flush();

        assertThat(notifications.findByRecipientIdOrderByCreatedAtDesc(author.getId(), PageRequest.of(0, 10)))
                .extracting(Notification::getMessage).containsExactly("Secondo", "Primo");
        assertThat(notifications.countByRecipientIdAndReadAtIsNull(author.getId())).isEqualTo(1);
    }
}
