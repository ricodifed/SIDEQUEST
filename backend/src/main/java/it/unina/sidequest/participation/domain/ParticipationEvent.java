package it.unina.sidequest.participation.domain;

/** Evento di dominio di una partecipazione. */
public record ParticipationEvent(
        Kind kind,
        Long participationId,
        Long missionId,
        String missionTitle,
        Long participantId,
        String participantNickname,
        Long authorId,
        ParticipationStatus status,
        int score,
        String objectiveTitle) {

    public enum Kind {
        /** Un utente ha accettato la missione. */
        ACCEPTED,
        /** Prova inviata per un obiettivo che l'autore deve revisionare. */
        PROOF_AWAITING_REVIEW,
        PROOF_APPROVED,
        PROOF_REJECTED,
        /** La partecipazione e' entrata in uno stato di esito (o in attesa di revisione). */
        STATUS_CHANGED
    }

    static ParticipationEvent of(Kind kind, Participation p, String objectiveTitle) {
        return new ParticipationEvent(kind, p.getId(), p.getMission().getId(), p.getMission().getTitle(),
                p.getParticipant().getId(), p.getParticipant().getNickname(), p.getMission().getAuthor().getId(),
                p.getStatus(), p.getScore(), objectiveTitle);
    }
}
