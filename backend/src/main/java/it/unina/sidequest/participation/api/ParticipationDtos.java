package it.unina.sidequest.participation.api;

import it.unina.sidequest.mission.domain.Mission;
import it.unina.sidequest.mission.domain.MissionMode;
import it.unina.sidequest.mission.domain.Objective;
import it.unina.sidequest.mission.domain.VerificationType;
import it.unina.sidequest.participation.domain.ObjectiveProgress;
import it.unina.sidequest.participation.domain.Participation;
import it.unina.sidequest.participation.domain.ParticipationStatus;
import it.unina.sidequest.participation.domain.ProgressStatus;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * DTO delle partecipazioni. Il tempo residuo lo calcola sempre il server; il client riceve
 * anche {@code serverNow} per allineare il proprio conto alla rovescia senza fidarsi del
 * proprio orologio. La risposta attesa degli obiettivi AUTO non e' mai inclusa.
 */
public final class ParticipationDtos {

    private ParticipationDtos() {
    }

    public record ProgressView(ProgressStatus status, String proofText, boolean hasImage, int attempts,
                               Instant submittedAt, Instant reviewedAt, String reviewNote) {
        static ProgressView of(ObjectiveProgress p) {
            return new ProgressView(p.getStatus(), p.getProofText(), p.getProofImage() != null, p.getAttempts(),
                    p.getSubmittedAt(), p.getReviewedAt(), p.getReviewNote());
        }
    }

    public record ParticipantObjective(Long id, int position, String title, String description, int points,
                                       boolean mandatory, VerificationType verificationType,
                                       ProgressView progress) {
        static ParticipantObjective of(Objective o, Optional<ObjectiveProgress> progress) {
            return new ParticipantObjective(o.getId(), o.getPosition(), o.getTitle(), o.getDescription(),
                    o.getPoints(), o.isMandatory(), o.getVerificationType(),
                    progress.map(ProgressView::of).orElse(null));
        }
    }

    /**
     * Vista completa per il partecipante (e per l'autore della missione).
     *
     * @param remainingSeconds secondi rimasti secondo il server; null per le missioni senza timer
     * @param acceptsProofs    true se in questo istante il server accetterebbe una prova
     */
    public record ParticipationView(Long id, ParticipationStatus status, Long missionId, String missionTitle,
                                    String missionSummary, MissionMode mode, Integer durationMinutes,
                                    Long participantId, String participantNickname, Instant acceptedAt, Instant deadline,
                                    Instant closedAt, Instant serverNow, Long remainingSeconds, int score,
                                    int maxScore, boolean acceptsProofs, List<ParticipantObjective> objectives) {

        public static ParticipationView of(Participation p, Instant now) {
            Mission m = p.getMission();
            List<ParticipantObjective> objectives = m.getObjectives().stream()
                    .map(o -> ParticipantObjective.of(o, p.progressFor(o)))
                    .toList();
            return new ParticipationView(p.getId(), p.getStatus(), m.getId(), m.getTitle(), m.getSummary(),
                    m.getMode(), m.getDurationMinutes(), p.getParticipant().getId(),
                    p.getParticipant().getNickname(), p.getAcceptedAt(),
                    p.getDeadline(), p.getClosedAt(), now, secondsLeft(p, now), p.getScore(), m.maxScore(),
                    p.getStatus().acceptsSubmissions() && !p.isPastDeadline(now), objectives);
        }
    }

    public record ParticipationSummary(Long id, Long missionId, String missionTitle, MissionMode mode,
                                       ParticipationStatus status, Instant acceptedAt, Instant deadline,
                                       Instant closedAt, Long remainingSeconds, int score) {
        public static ParticipationSummary of(Participation p, Instant now) {
            Mission m = p.getMission();
            return new ParticipationSummary(p.getId(), m.getId(), m.getTitle(), m.getMode(), p.getStatus(),
                    p.getAcceptedAt(), p.getDeadline(), p.getClosedAt(), secondsLeft(p, now), p.getScore());
        }
    }

    /** Una riga dell'elenco dei partecipanti di una missione, visibile solo all'autore. */
    public record MissionParticipant(Long id, String participantNickname, ParticipationStatus status,
                                     Instant acceptedAt, Instant closedAt, int score, int maxScore) {
        public static MissionParticipant of(Participation p) {
            return new MissionParticipant(p.getId(), p.getParticipant().getNickname(), p.getStatus(),
                    p.getAcceptedAt(), p.getClosedAt(), p.getScore(), p.getMission().maxScore());
        }
    }

    /** Per eccesso: il conto alla rovescia del client non deve arrivare a zero prima della scadenza. */
    private static Long secondsLeft(Participation p, Instant now) {
        return p.remaining(now).map(left -> left.plusSeconds(1).minusNanos(1).toSeconds()).orElse(null);
    }
}
