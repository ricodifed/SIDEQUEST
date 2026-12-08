package it.unina.sidequest.support;

import it.unina.sidequest.mission.domain.Mission;
import it.unina.sidequest.mission.domain.MissionCategory;
import it.unina.sidequest.mission.domain.MissionContent;
import it.unina.sidequest.mission.domain.MissionMode;
import it.unina.sidequest.mission.domain.ObjectiveSpec;
import it.unina.sidequest.mission.domain.VerificationType;
import it.unina.sidequest.user.domain.Role;
import it.unina.sidequest.user.domain.User;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;

/** Oggetti di dominio pronti per i test di unita' (senza database). */
public final class Fixtures {

    public static final Instant T0 = Instant.parse("2026-12-08T10:00:00Z");

    private Fixtures() {
    }

    /** Utente con id assegnato, come se fosse gia' salvato. */
    public static User user(long id) {
        User user = new User("user" + id + "@test.it", "user" + id, "hash", Role.USER, T0);
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    public static ObjectiveSpec auto(String title, int points, boolean mandatory, String answer) {
        return new ObjectiveSpec(title, null, points, mandatory, VerificationType.AUTO, answer);
    }

    public static ObjectiveSpec review(String title, int points, boolean mandatory) {
        return new ObjectiveSpec(title, null, points, mandatory, VerificationType.REVIEW, null);
    }

    public static MissionContent ordinary(List<ObjectiveSpec> objectives) {
        return new MissionContent("Caccia al tesoro", "Una breve missione nel centro storico.",
                MissionCategory.EXPLORATION, MissionMode.ORDINARY, null, null, null, null, objectives);
    }

    public static MissionContent secret(int minutes, List<ObjectiveSpec> objectives) {
        return new MissionContent("Foto segreta", "Una missione fotografica a tempo.",
                MissionCategory.PHOTOGRAPHY, MissionMode.TIMED_SECRET, minutes, null, null, null, objectives);
    }

    public static Mission published(User author, MissionContent content) {
        Mission mission = Mission.draft(author, content, T0);
        mission.publish(T0);
        return mission;
    }
}
