package it.unina.sidequest.participation.repository;

import it.unina.sidequest.mission.domain.Mission;
import it.unina.sidequest.participation.domain.Participation;
import it.unina.sidequest.participation.domain.ParticipationStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public interface ParticipationRepository extends JpaRepository<Participation, Long> {

    @Query("select p.status from Participation p where p.mission.id = :missionId and p.participant.id = :userId")
    List<ParticipationStatus> findStatusesByMissionAndParticipant(@Param("missionId") Long missionId,
                                                                  @Param("userId") Long userId);

    long countByMissionId(Long missionId);

    List<Participation> findByMissionIdAndStatusIn(Long missionId, Collection<ParticipationStatus> statuses);

    List<Participation> findByParticipantIdAndMissionIdIn(Long participantId, Collection<Long> missionIds);

    /** Tentativi di un utente sulle missioni date, raggruppati per id della missione. */
    default Map<Long, List<Participation>> attemptsByMission(Long participantId, Collection<Mission> missions) {
        return findByParticipantIdAndMissionIdIn(participantId, missions.stream().map(Mission::getId).toList()).stream()
                .collect(Collectors.groupingBy(p -> p.getMission().getId()));
    }

    List<Participation> findByParticipantIdOrderByAcceptedAtDescIdDesc(Long participantId);

    List<Participation> findByMissionIdOrderByAcceptedAtDescIdDesc(Long missionId);

    /** Partecipazioni ancora aperte la cui scadenza e' gia' passata: le chiude il job schedulato. */
    @Query("select p.id from Participation p where p.deadline <= :now and p.status in :statuses")
    List<Long> findDueIds(@Param("now") Instant now, @Param("statuses") Collection<ParticipationStatus> statuses);

    @Query("""
            select p.id from Participation p
            where p.participant.id = :userId and p.deadline <= :now and p.status in :statuses""")
    List<Long> findDueIdsOf(@Param("userId") Long userId, @Param("now") Instant now,
                            @Param("statuses") Collection<ParticipationStatus> statuses);

    @Query("""
            select p.id from Participation p
            where p.mission.id = :missionId and p.deadline <= :now and p.status in :statuses""")
    List<Long> findDueIdsOfMission(@Param("missionId") Long missionId, @Param("now") Instant now,
                                   @Param("statuses") Collection<ParticipationStatus> statuses);

    /**
     * Blocca la riga fino alla fine della transazione, per chi sta per modificarla. Le prove stanno in un'altra
     * tabella: senza blocco due revisioni simultanee non vedrebbero l'una l'esito dell'altra e nessuna delle due
     * concluderebbe la partecipazione.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Participation p where p.id = :id")
    Optional<Participation> findByIdForUpdate(@Param("id") Long id);

    /** Blocca la riga solo se la partecipazione e' scaduta e ancora aperta; altrimenti vuoto. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Participation p where p.id = :id and p.deadline <= :now and p.status in :statuses")
    Optional<Participation> findDueForUpdate(@Param("id") Long id, @Param("now") Instant now,
                                             @Param("statuses") Collection<ParticipationStatus> statuses);
}
