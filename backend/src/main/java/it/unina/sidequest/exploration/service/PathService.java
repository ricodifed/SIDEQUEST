package it.unina.sidequest.exploration.service;

import it.unina.sidequest.auth.security.SessionUser;
import it.unina.sidequest.common.api.ApiException;
import it.unina.sidequest.common.api.PageResponse;
import it.unina.sidequest.exploration.api.ExplorationDtos.PathDetail;
import it.unina.sidequest.exploration.api.ExplorationDtos.PathRequest;
import it.unina.sidequest.exploration.api.ExplorationDtos.PathStepView;
import it.unina.sidequest.exploration.api.ExplorationDtos.PathSummary;
import it.unina.sidequest.exploration.domain.Path;
import it.unina.sidequest.exploration.domain.PathProgress;
import it.unina.sidequest.exploration.domain.PathProgress.Outcome;
import it.unina.sidequest.exploration.domain.PathProgress.StepInput;
import it.unina.sidequest.exploration.domain.PathStatus;
import it.unina.sidequest.exploration.domain.PathStep;
import it.unina.sidequest.exploration.repository.PathRepository;
import it.unina.sidequest.mission.domain.Mission;
import it.unina.sidequest.mission.domain.MissionStatus;
import it.unina.sidequest.mission.repository.MissionRepository;
import it.unina.sidequest.participation.domain.Participation;
import it.unina.sidequest.participation.domain.ParticipationStatus;
import it.unina.sidequest.participation.repository.ParticipationRepository;
import it.unina.sidequest.user.domain.User;
import it.unina.sidequest.user.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Casi d'uso dei percorsi (R19). Il progresso non e' salvato: si calcola dalle partecipazioni
 * dell'utente, cosi' resta sempre coerente con gli esiti delle missioni (nessuna doppia fonte).
 */
@Service
public class PathService {

    private final PathRepository paths;
    private final MissionRepository missions;
    private final ParticipationRepository participations;
    private final UserRepository users;
    private final Clock clock;

    public PathService(PathRepository paths, MissionRepository missions, ParticipationRepository participations,
                       UserRepository users, Clock clock) {
        this.paths = paths;
        this.missions = missions;
        this.participations = participations;
        this.users = users;
        this.clock = clock;
    }

    @Transactional
    public PathDetail create(SessionUser actor, PathRequest request) {
        User author = users.findById(actor.id()).orElseThrow(() -> ApiException.notFound("Utente"));
        Path path = paths.save(Path.draft(author, request.title(), request.summary(),
                loadMissions(request.missionIds()), clock.instant()));
        return detail(path, actor);
    }

    @Transactional
    public PathDetail update(SessionUser actor, Long pathId, PathRequest request) {
        Path path = loadOwned(actor, pathId);
        path.update(request.title(), request.summary(), loadMissions(request.missionIds()), clock.instant());
        paths.flush();
        return detail(path, actor);
    }

    @Transactional
    public PathDetail publish(SessionUser actor, Long pathId) {
        Path path = loadOwned(actor, pathId);
        path.publish(clock.instant());
        return detail(path, actor);
    }

    /** L'autore archivia i propri percorsi; un admin qualsiasi percorso. */
    @Transactional
    public PathDetail archive(SessionUser actor, Long pathId) {
        Path path = load(pathId);
        if (!path.isAuthoredBy(actor.id()) && !actor.isAdmin()) {
            throw ApiException.forbidden("Solo l'autore o un amministratore possono archiviare il percorso");
        }
        path.archive(clock.instant());
        return detail(path, actor);
    }

    @Transactional(readOnly = true)
    public PageResponse<PathSummary> published(Pageable pageable) {
        Page<Path> page = paths.findByStatusOrderByPublishedAtDesc(PathStatus.PUBLISHED, pageable);
        return new PageResponse<>(page.map(PathService::summary).getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }

    @Transactional(readOnly = true)
    public List<PathSummary> mine(SessionUser actor) {
        return paths.findByAuthorIdOrderByCreatedAtDesc(actor.id()).stream().map(PathService::summary).toList();
    }

    /** Pubblicati per tutti; bozze e archiviati solo per l'autore (per gli altri non esistono). */
    @Transactional(readOnly = true)
    public PathDetail get(SessionUser viewer, Long pathId) {
        Path path = load(pathId);
        boolean own = viewer != null && path.isAuthoredBy(viewer.id());
        if (path.getStatus() != PathStatus.PUBLISHED && !own) {
            throw ApiException.notFound("Percorso");
        }
        return detail(path, viewer);
    }

    // ---- supporto -----------------------------------------------------------------------------

    private PathDetail detail(Path path, SessionUser viewer) {
        List<Mission> stepMissions = path.getSteps().stream().map(PathStep::getMission).toList();
        Map<Long, List<Participation>> attempts = viewer == null ? Map.of()
                : participations.findByParticipantIdAndMissionIdIn(viewer.id(),
                                stepMissions.stream().map(Mission::getId).toList()).stream()
                        .collect(Collectors.groupingBy(p -> p.getMission().getId()));

        List<StepInput> inputs = new ArrayList<>();
        for (Mission mission : stepMissions) {
            List<Participation> mine = attempts.getOrDefault(mission.getId(), List.of());
            inputs.add(new StepInput(mission.getStatus() == MissionStatus.PUBLISHED,
                    viewer != null && mission.isAuthoredBy(viewer.id()), outcomeOf(mission, mine)));
        }
        PathProgress progress = PathProgress.evaluate(inputs);

        List<PathStepView> steps = new ArrayList<>();
        for (int i = 0; i < stepMissions.size(); i++) {
            Mission m = stepMissions.get(i);
            Long latest = attempts.getOrDefault(m.getId(), List.of()).stream()
                    .max(Comparator.comparing(Participation::getAcceptedAt)).map(Participation::getId).orElse(null);
            steps.add(new PathStepView(i, m.getId(), m.getTitle(), m.getCategory(), m.getMode(),
                    m.getDurationMinutes(), m.getPlaceName(), m.getStatus() == MissionStatus.PUBLISHED,
                    progress.states().get(i), latest));
        }
        boolean own = viewer != null && path.isAuthoredBy(viewer.id());
        return new PathDetail(path.getId(), path.getTitle(), path.getSummary(), path.getAuthor().getNickname(),
                path.getStatus(), own, path.getPublishedAt(), steps, progress.completed(), progress.countable(),
                progress.percent(), progress.nextStep(), progress.pathCompleted(), progress.blocked());
    }

    /**
     * Esito dell'utente su una missione: completata se almeno un tentativo lo e'; in corso se ne ha
     * uno attivo; fallita se la missione e' segreta e l'ha gia' tentata senza successo (D9: non si
     * riprova); altrimenti non iniziata (anche dopo un abbandono di una missione ordinaria).
     */
    static Outcome outcomeOf(Mission mission, List<Participation> attempts) {
        if (attempts.stream().anyMatch(p -> p.getStatus() == ParticipationStatus.COMPLETED)) {
            return Outcome.COMPLETED;
        }
        if (attempts.stream().anyMatch(p -> p.getStatus().isActive())) {
            return Outcome.IN_PROGRESS;
        }
        if (mission.isSecret() && !attempts.isEmpty()) {
            return Outcome.FAILED;
        }
        return Outcome.NOT_STARTED;
    }

    private List<Mission> loadMissions(List<Long> ids) {
        Map<Long, Mission> found = missions.findAllById(ids).stream()
                .collect(Collectors.toMap(Mission::getId, Function.identity()));
        List<Mission> ordered = new ArrayList<>(ids.size());
        for (Long id : ids) {
            Mission mission = found.get(id);
            if (mission == null) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "MISSION_NOT_FOUND", "Missione " + id + " inesistente");
            }
            ordered.add(mission);
        }
        return ordered;
    }

    private static PathSummary summary(Path p) {
        return new PathSummary(p.getId(), p.getTitle(), p.getSummary(), p.getAuthor().getNickname(), p.getStatus(),
                p.getSteps().size(), p.getPublishedAt());
    }

    private Path load(Long id) {
        return paths.findById(id).orElseThrow(() -> ApiException.notFound("Percorso"));
    }

    private Path loadOwned(SessionUser actor, Long id) {
        Path path = load(id);
        if (!path.isAuthoredBy(actor.id())) {
            throw ApiException.forbidden("Solo l'autore puo' modificare il percorso");
        }
        return path;
    }
}
