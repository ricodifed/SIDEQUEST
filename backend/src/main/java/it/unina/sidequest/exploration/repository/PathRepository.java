package it.unina.sidequest.exploration.repository;

import it.unina.sidequest.exploration.domain.Path;
import it.unina.sidequest.exploration.domain.PathStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PathRepository extends JpaRepository<Path, Long> {

    @EntityGraph(attributePaths = "author")
    Page<Path> findByStatusOrderByPublishedAtDescIdDesc(PathStatus status, Pageable pageable);

    List<Path> findByAuthorIdOrderByCreatedAtDescIdDesc(Long authorId);
}
