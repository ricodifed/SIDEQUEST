package it.unina.sidequest.explore.service;

import it.unina.sidequest.auth.security.SessionUser;
import it.unina.sidequest.common.api.ApiException;
import it.unina.sidequest.common.domain.DomainRuleException;
import it.unina.sidequest.explore.api.ExploreDtos.Availability;
import it.unina.sidequest.explore.api.ExploreDtos.MapPoint;
import it.unina.sidequest.explore.api.ExploreDtos.MissionCard;
import it.unina.sidequest.explore.api.ExploreDtos.MissionDetail;
import it.unina.sidequest.explore.api.ExploreDtos.ViewerState;
import it.unina.sidequest.mission.domain.Mission;
import it.unina.sidequest.mission.domain.MissionCategory;
import it.unina.sidequest.mission.domain.MissionStatus;
import it.unina.sidequest.mission.repository.MissionRepository;
import it.unina.sidequest.participation.domain.AcceptancePolicy;
import it.unina.sidequest.participation.domain.Participation;
import it.unina.sidequest.participation.domain.ParticipationStatus;
import it.unina.sidequest.participation.repository.ParticipationRepository;
import it.unina.sidequest.common.api.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Catalogo pubblico delle missioni (R03): elenco, mappa e dettaglio, anche per anonimi.
 * Mostra solo missioni pubblicate e calcola per ciascuna la situazione di chi guarda.
 */
@Service
public class ExploreService {

    /** Limite di sicurezza per i marker della mappa. */
    static final int MAP_LIMIT = 500;
    static final Sort NEWEST_FIRST = Sort.by(Sort.Order.desc("publishedAt"), Sort.Order.desc("id"));

    private final MissionRepository missions;
    private final ParticipationRepository participations;

    public ExploreService(MissionRepository missions, ParticipationRepository participations) {
        this.missions = missions;
        this.participations = participations;
    }

    public record Filters(String text, MissionCategory category, boolean onlyAvailable) {
    }


    @Transactional(readOnly = true)
    public PageResponse<MissionCard> search(SessionUser viewer, Filters filters, Pageable pageable) {
        Pageable sorted = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), NEWEST_FIRST);
        Page<Mission> page = missions.findAll(specification(viewer, filters), sorted);
        Map<Long, ViewerState> states = viewerStates(viewer, page.getContent());
        return new PageResponse<>(page.getContent().stream().map(m -> MissionCard.of(m, states.get(m.getId()))).toList(),
                page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }

    @Transactional(readOnly = true)
    public List<MapPoint> mapPoints(SessionUser viewer, Filters filters) {
        Specification<Mission> spec = specification(viewer, filters).and(MissionSpecifications.hasLocation());
        List<Mission> found = missions.findAll(spec, PageRequest.of(0, MAP_LIMIT, NEWEST_FIRST)).getContent();
        Map<Long, ViewerState> states = viewerStates(viewer, found);
        return found.stream().map(m -> MapPoint.of(m, states.get(m.getId()))).toList();
    }

    /** Dettaglio di una missione pubblicata; bozze e archiviate non esistono per il catalogo. */
    @Transactional(readOnly = true)
    public MissionDetail detail(SessionUser viewer, Long missionId) {
        Mission mission = missions.findById(missionId)
                .filter(m -> m.getStatus() == MissionStatus.PUBLISHED)
                .orElseThrow(() -> ApiException.notFound("Missione"));
        return MissionDetail.of(mission, viewerStates(viewer, List.of(mission)).get(mission.getId()));
    }

    /**
     * Card del catalogo per un elenco di missioni gia' caricate, con la situazione di chi guarda.
     * Usato anche da moduli che selezionano le missioni con criteri propri (per esempio la distanza).
     */
    @Transactional(readOnly = true)
    public Map<Long, MissionCard> cards(SessionUser viewer, List<Mission> list) {
        Map<Long, ViewerState> states = viewerStates(viewer, list);
        return list.stream().collect(Collectors.toMap(Mission::getId, m -> MissionCard.of(m, states.get(m.getId()))));
    }

    private static Specification<Mission> specification(SessionUser viewer, Filters filters) {
        Specification<Mission> spec = Specification.where(MissionSpecifications.published())
                .and(MissionSpecifications.matches(filters.text()))
                .and(MissionSpecifications.inCategory(filters.category()));
        if (filters.onlyAvailable() && viewer != null) {
            spec = spec.and(MissionSpecifications.acceptableBy(viewer.id()));
        }
        return spec;
    }

    private Map<Long, ViewerState> viewerStates(SessionUser viewer, List<Mission> list) {
        if (list.isEmpty()) {
            return Map.of();
        }
        Map<Long, List<Participation>> mine = viewer == null ? Map.of()
                : participations.findByParticipantIdAndMissionIdIn(viewer.id(),
                                list.stream().map(Mission::getId).toList()).stream()
                        .collect(Collectors.groupingBy(p -> p.getMission().getId()));
        return list.stream().collect(Collectors.toMap(Mission::getId,
                m -> stateOf(m, viewer, mine.getOrDefault(m.getId(), List.of()))));
    }

    /**
     * Riusa le regole di {@link AcceptancePolicy}: la situazione mostrata nel catalogo
     * non puo' divergere da quella che il server applichera' all'accettazione.
     */
    static ViewerState stateOf(Mission mission, SessionUser viewer, List<Participation> attempts) {
        if (viewer == null) {
            return new ViewerState(Availability.AVAILABLE, null);
        }
        if (mission.isAuthoredBy(viewer.id())) {
            return new ViewerState(Availability.OWN, null);
        }
        Optional<Participation> latest = attempts.stream().max(Comparator.comparing(Participation::getAcceptedAt));
        Long latestId = latest.map(Participation::getId).orElse(null);
        try {
            AcceptancePolicy.check(mission, viewer.id(),
                    attempts.stream().map(Participation::getStatus).toList());
            return new ViewerState(Availability.AVAILABLE, null);
        } catch (DomainRuleException e) {
            return switch (e.getCode()) {
                case AcceptancePolicy.ALREADY_ACTIVE -> new ViewerState(Availability.IN_PROGRESS,
                        attempts.stream().filter(p -> p.getStatus().isActive()).findFirst()
                                .map(Participation::getId).orElse(latestId));
                case AcceptancePolicy.ALREADY_COMPLETED -> new ViewerState(Availability.COMPLETED,
                        attempts.stream().filter(p -> p.getStatus() == ParticipationStatus.COMPLETED).findFirst()
                                .map(Participation::getId).orElse(latestId));
                case AcceptancePolicy.SECRET_ALREADY_ATTEMPTED -> new ViewerState(Availability.ALREADY_ATTEMPTED, latestId);
                default -> new ViewerState(Availability.AVAILABLE, null);
            };
        }
    }
}
