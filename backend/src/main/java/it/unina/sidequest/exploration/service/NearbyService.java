package it.unina.sidequest.exploration.service;

import it.unina.sidequest.auth.security.SessionUser;
import it.unina.sidequest.explore.api.ExploreDtos.MissionCard;
import it.unina.sidequest.explore.service.ExploreService;
import it.unina.sidequest.exploration.api.ExplorationDtos.NearbyMission;
import it.unina.sidequest.exploration.api.ExplorationDtos.NearbyResult;
import it.unina.sidequest.exploration.domain.GeoDistance;
import it.unina.sidequest.exploration.domain.GeoDistance.BoundingBox;
import it.unina.sidequest.mission.domain.Mission;
import it.unina.sidequest.mission.domain.MissionStatus;
import it.unina.sidequest.mission.repository.MissionRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Missioni vicine a un punto (R20). Il database prefiltra con un rettangolo di lat/lng
 * (usa gli indici e scarta quasi tutto); la distanza esatta e l'ordinamento li calcola il
 * server con Haversine.
 */
@Service
public class NearbyService {

    public static final double DEFAULT_RADIUS_KM = 5;
    public static final double MAX_RADIUS_KM = 50;
    static final int MAX_RESULTS = 50;
    private static final int MAX_CANDIDATES = 1000;

    private final MissionRepository missions;
    private final ExploreService explore;

    public NearbyService(MissionRepository missions, ExploreService explore) {
        this.missions = missions;
        this.explore = explore;
    }

    @Transactional(readOnly = true)
    public NearbyResult nearby(SessionUser viewer, double lat, double lng, double radiusKm) {
        BoundingBox box = GeoDistance.boundingBox(lat, lng, radiusKm);
        List<Mission> candidates = missions.findAll(inBox(box), PageRequest.of(0, MAX_CANDIDATES)).getContent();

        record Scored(Mission mission, double km) {
        }
        List<Scored> within = candidates.stream()
                .map(m -> new Scored(m, GeoDistance.haversineKm(lat, lng,
                        m.getLocation().getLatitude(), m.getLocation().getLongitude())))
                .filter(s -> s.km() <= radiusKm)
                .sorted(Comparator.comparingDouble(Scored::km).thenComparing(s -> s.mission().getId()))
                .limit(MAX_RESULTS)
                .toList();

        Map<Long, MissionCard> cards = explore.cards(viewer, within.stream().map(Scored::mission).toList());
        List<NearbyMission> items = within.stream()
                .map(s -> new NearbyMission(cards.get(s.mission().getId()), Math.round(s.km() * 100) / 100.0))
                .toList();
        return new NearbyResult(lat, lng, radiusKm, items);
    }

    /** Missioni pubblicate con un luogo dentro il rettangolo. */
    private static Specification<Mission> inBox(BoundingBox box) {
        return (root, query, cb) -> cb.and(
                cb.equal(root.get("status"), MissionStatus.PUBLISHED),
                cb.between(root.get("location").get("latitude"), box.minLat(), box.maxLat()),
                cb.between(root.get("location").get("longitude"), box.minLng(), box.maxLng()));
    }
}
