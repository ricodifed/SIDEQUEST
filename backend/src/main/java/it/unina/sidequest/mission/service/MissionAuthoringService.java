package it.unina.sidequest.mission.service;

import it.unina.sidequest.auth.security.SessionUser;
import it.unina.sidequest.common.api.ApiException;
import it.unina.sidequest.mission.api.MissionAuthoringDtos.AuthorMissionSummary;
import it.unina.sidequest.mission.api.MissionAuthoringDtos.AuthorMissionView;
import it.unina.sidequest.mission.api.MissionAuthoringDtos.MissionRequest;
import it.unina.sidequest.mission.domain.Mission;
import it.unina.sidequest.mission.repository.MissionRepository;
import it.unina.sidequest.user.domain.User;
import it.unina.sidequest.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.Optional;

/**
 * Casi d'uso dell'autore (R02). Le regole sul contenuto e sugli stati sono nel dominio
 * ({@link Mission}); qui si caricano i dati e si controlla chi sta agendo.
 */
@Service
public class MissionAuthoringService {

    private final MissionRepository missions;
    private final MissionUsage usage;
    private final UserRepository users;
    private final Clock clock;

    public MissionAuthoringService(MissionRepository missions, MissionUsage usage,
                                   UserRepository users, Clock clock) {
        this.missions = missions;
        this.usage = usage;
        this.users = users;
        this.clock = clock;
    }

    @Transactional
    public AuthorMissionView create(SessionUser actor, MissionRequest request) {
        User author = users.findById(actor.id()).orElseThrow(() -> ApiException.notFound("Utente non trovato"));
        Mission mission = missions.save(Mission.draft(author, request.toContent(), clock.instant()));
        return AuthorMissionView.of(mission, 0);
    }

    @Transactional
    public AuthorMissionView update(SessionUser actor, Long missionId, MissionRequest request) {
        Mission mission = requireOwned(actor, missions.findByIdForUpdate(missionId));
        boolean started = usage.hasParticipants(missionId);
        mission.update(request.toContent(), started, clock.instant());
        missions.flush();
        return view(mission);
    }

    @Transactional
    public AuthorMissionView publish(SessionUser actor, Long missionId) {
        Mission mission = loadOwned(actor, missionId);
        mission.publish(clock.instant());
        return view(missions.save(mission));
    }

    /**
     * L'autore archivia le proprie missioni; un admin puo' archiviare qualsiasi missione.
     * Restituisce il riepilogo, senza obiettivi: le risposte attese le vede solo l'autore (D18).
     */
    @Transactional
    public AuthorMissionSummary archive(SessionUser actor, Long missionId) {
        Mission mission = load(missionId);
        if (!mission.isAuthoredBy(actor.id()) && !actor.isAdmin()) {
            throw ApiException.forbidden("Solo l'autore o un amministratore possono archiviare la missione");
        }
        mission.archive(clock.instant());
        return summary(missions.save(mission));
    }

    @Transactional(readOnly = true)
    public AuthorMissionView manage(SessionUser actor, Long missionId) {
        return view(loadOwned(actor, missionId));
    }

    @Transactional(readOnly = true)
    public List<AuthorMissionSummary> mine(SessionUser actor) {
        return missions.findByAuthorIdOrderByCreatedAtDescIdDesc(actor.id()).stream()
                .map(this::summary)
                .toList();
    }

    private AuthorMissionView view(Mission mission) {
        return AuthorMissionView.of(mission, usage.participantsCount(mission.getId()));
    }

    private AuthorMissionSummary summary(Mission mission) {
        return AuthorMissionSummary.of(mission, usage.participantsCount(mission.getId()));
    }

    private Mission load(Long missionId) {
        return require(missions.findById(missionId));
    }

    /** Controllo di ownership: solo l'autore gestisce il contenuto della missione. */
    private Mission loadOwned(SessionUser actor, Long missionId) {
        return requireOwned(actor, missions.findById(missionId));
    }

    private static Mission require(Optional<Mission> found) {
        return found.orElseThrow(() -> ApiException.notFound("Missione non trovata"));
    }

    private static Mission requireOwned(SessionUser actor, Optional<Mission> found) {
        Mission mission = require(found);
        if (!mission.isAuthoredBy(actor.id())) {
            throw ApiException.forbidden("Solo l'autore puo' gestire questa missione");
        }
        return mission;
    }
}
