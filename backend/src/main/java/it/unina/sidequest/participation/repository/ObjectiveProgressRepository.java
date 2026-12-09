package it.unina.sidequest.participation.repository;

import it.unina.sidequest.participation.domain.ObjectiveProgress;
import it.unina.sidequest.participation.domain.ParticipationStatus;
import it.unina.sidequest.participation.domain.ProgressStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface ObjectiveProgressRepository extends JpaRepository<ObjectiveProgress, Long> {

    /**
     * Coda di revisione dell'autore: una sola query con tutto cio' che serve alla lista.
     * Solo le partecipazioni ancora aperte: una prova di una partecipazione conclusa
     * (completata, abbandonata o scaduta) non si puo' piu' revisionare.
     */
    @Query("""
            select pr from ObjectiveProgress pr
              join fetch pr.participation p
              join fetch p.mission m
              join fetch p.participant
              join fetch pr.objective
            where m.author.id = :authorId and pr.status = :status and p.status in :openStatuses
            order by pr.submittedAt asc""")
    List<ObjectiveProgress> findPendingForAuthor(@Param("authorId") Long authorId,
                                                 @Param("status") ProgressStatus status,
                                                 @Param("openStatuses") Collection<ParticipationStatus> openStatuses);
}
