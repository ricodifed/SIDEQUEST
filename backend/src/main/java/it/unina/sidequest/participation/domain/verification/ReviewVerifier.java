package it.unina.sidequest.participation.domain.verification;

import it.unina.sidequest.mission.domain.Objective;
import it.unina.sidequest.mission.domain.VerificationType;
import it.unina.sidequest.participation.domain.Proof;
import it.unina.sidequest.participation.domain.ProgressStatus;

/** Verifica REVIEW: la prova resta in attesa finche' l'autore non decide. */
public class ReviewVerifier implements ProofVerifier {

    @Override
    public VerificationType supports() {
        return VerificationType.REVIEW;
    }

    @Override
    public ProgressStatus verify(Objective objective, Proof proof) {
        return ProgressStatus.PENDING_REVIEW;
    }
}
