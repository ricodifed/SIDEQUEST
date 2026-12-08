package it.unina.sidequest.mission.repository;

import it.unina.sidequest.mission.domain.Mission;
import it.unina.sidequest.mission.domain.MissionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface MissionRepository extends JpaRepository<Mission, Long>, JpaSpecificationExecutor<Mission> {

    List<Mission> findByAuthorIdOrderByCreatedAtDesc(Long authorId);

    List<Mission> findByStatus(MissionStatus status);
}
