package it.unina.sidequest.mission.repository;

import it.unina.sidequest.mission.domain.Mission;
import it.unina.sidequest.mission.domain.MissionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface MissionRepository extends JpaRepository<Mission, Long>, JpaSpecificationExecutor<Mission> {

    List<Mission> findByAuthorIdOrderByCreatedAtDesc(Long authorId);

    List<Mission> findByStatus(MissionStatus status);

    /** Catalogo: l'autore si carica nella stessa query, per evitare una query per riga (N+1). */
    @Override
    @EntityGraph(attributePaths = "author")
    Page<Mission> findAll(Specification<Mission> spec, Pageable pageable);
}
