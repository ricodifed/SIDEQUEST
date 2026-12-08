package it.unina.sidequest.participation.repository;

import it.unina.sidequest.participation.domain.Participation;
import it.unina.sidequest.participation.domain.ParticipationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

public interface ParticipationRepository extends JpaRepository<Participation, Long> {

    @Query("select p.status from Participation p where p.mission.id = :missionId and p.participant.id = :userId")
    List<ParticipationStatus> findStatusesByMissionAndParticipant(@Param("missionId") Long missionId,
                                                                  @Param("userId") Long userId);

    boolean existsByMissionId(Long missionId);

    long countByMissionId(Long missionId);

    List<Participation> findByMissionIdAndStatusIn(Long missionId, Collection<ParticipationStatus> statuses);

    List<Participation> findByParticipantIdAndMissionIdIn(Long participantId, Collection<Long> missionIds);

    List<Participation> findByParticipantIdOrderByAcceptedAtDesc(Long participantId);

    List<Participation> findByMissionIdOrderByAcceptedAtDesc(Long missionId);

    /** Partecipazioni ancora aperte la cui scadenza e' gia' passata: le chiude il job schedulato. */
    @Query("select p from Participation p where p.deadline is not null and p.deadline <= :now and p.status in :statuses")
    List<Participation> findOpenPastDeadline(@Param("now") Instant now,
                                             @Param("statuses") Collection<ParticipationStatus> statuses);
}
