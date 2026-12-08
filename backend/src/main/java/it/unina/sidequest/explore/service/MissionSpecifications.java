package it.unina.sidequest.explore.service;

import it.unina.sidequest.mission.domain.Mission;
import it.unina.sidequest.mission.domain.MissionCategory;
import it.unina.sidequest.mission.domain.MissionMode;
import it.unina.sidequest.mission.domain.MissionStatus;
import it.unina.sidequest.participation.domain.Participation;
import it.unina.sidequest.participation.domain.ParticipationStatus;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.util.EnumSet;
import java.util.Locale;

/**
 * Filtri del catalogo pubblico (R03) come Specification JPA: si combinano tra loro e
 * diventano un'unica query SQL con paginazione.
 */
final class MissionSpecifications {

    private MissionSpecifications() {
    }

    static Specification<Mission> published() {
        return (root, query, cb) -> cb.equal(root.get("status"), MissionStatus.PUBLISHED);
    }

    /** Parola chiave cercata in titolo, presentazione e nome del luogo, senza distinzione di maiuscole. */
    static Specification<Mission> matches(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String pattern = "%" + escapeLike(text.trim().toLowerCase(Locale.ROOT)) + "%";
        return (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("title")), pattern, '\\'),
                cb.like(cb.lower(root.get("summary")), pattern, '\\'),
                cb.like(cb.lower(cb.coalesce(root.get("placeName"), "")), pattern, '\\'));
    }

    static Specification<Mission> inCategory(MissionCategory category) {
        return category == null ? null : (root, query, cb) -> cb.equal(root.get("category"), category);
    }

    static Specification<Mission> hasLocation() {
        return (root, query, cb) -> cb.isNotNull(root.get("location").get("latitude"));
    }

    /**
     * Missioni che l'utente puo' accettare adesso, con le stesse regole di
     * {@code AcceptancePolicy}: non sue, nessun tentativo attivo o completato e,
     * per le segrete, nessun tentativo precedente.
     */
    static Specification<Mission> acceptableBy(Long userId) {
        return (root, query, cb) -> {
            Subquery<Long> blocking = query.subquery(Long.class);
            var p = blocking.from(Participation.class);
            EnumSet<ParticipationStatus> blockingStatuses = EnumSet.copyOf(ParticipationStatus.ACTIVE);
            blockingStatuses.add(ParticipationStatus.COMPLETED);
            blocking.select(p.get("id")).where(
                    cb.equal(p.get("mission"), root),
                    cb.equal(p.get("participant").get("id"), userId),
                    cb.or(p.get("status").in(blockingStatuses),
                            cb.equal(root.get("mode"), MissionMode.TIMED_SECRET)));
            return cb.and(
                    cb.notEqual(root.get("author").get("id"), userId),
                    cb.not(cb.exists(blocking)));
        };
    }

    private static String escapeLike(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
