package it.unina.sidequest.participation.domain.verification;

import it.unina.sidequest.mission.domain.Objective;
import it.unina.sidequest.mission.domain.VerificationType;
import it.unina.sidequest.participation.domain.Proof;
import it.unina.sidequest.participation.domain.ProgressStatus;

/** Strategy per la verifica di una prova appena inviata. */
public interface ProofVerifier {

    VerificationType supports();

    /** Esito immediato: VERIFIED, REJECTED oppure PENDING_REVIEW se decide una persona. */
    ProgressStatus verify(Objective objective, Proof proof);
}
