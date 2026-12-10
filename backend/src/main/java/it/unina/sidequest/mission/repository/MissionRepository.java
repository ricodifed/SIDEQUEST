package it.unina.sidequest.mission.repository;

import it.unina.sidequest.mission.domain.Mission;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MissionRepository extends JpaRepository<Mission, Long>, JpaSpecificationExecutor<Mission> {

    List<Mission> findByAuthorIdOrderByCreatedAtDescIdDesc(Long authorId);

    /**
     * Blocca la riga fino alla fine della transazione. Lo usano la modifica e l'accettazione: senza,
     * chi accetta mentre l'autore salva si troverebbe con regole diverse da quelle accettate (D10).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Mission m where m.id = :id")
    Optional<Mission> findByIdForUpdate(@Param("id") Long id);

    /** Catalogo: l'autore si carica nella stessa query, per evitare una query per riga (N+1). */
    @Override
    @EntityGraph(attributePaths = "author")
    Page<Mission> findAll(Specification<Mission> spec, Pageable pageable);
}
