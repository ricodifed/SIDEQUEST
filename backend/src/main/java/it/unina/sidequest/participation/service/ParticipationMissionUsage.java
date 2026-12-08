package it.unina.sidequest.participation.service;

import it.unina.sidequest.mission.service.MissionUsage;
import it.unina.sidequest.participation.repository.ParticipationRepository;
import org.springframework.stereotype.Component;

/** Implementa {@link MissionUsage} con i dati delle partecipazioni. */
@Component
class ParticipationMissionUsage implements MissionUsage {

    private final ParticipationRepository participations;

    ParticipationMissionUsage(ParticipationRepository participations) {
        this.participations = participations;
    }

    @Override
    public long participantsCount(Long missionId) {
        return participations.countByMissionId(missionId);
    }
}
