package it.unina.sidequest.participation.domain.verification;

import it.unina.sidequest.mission.domain.VerificationType;

import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Registro delle strategie di verifica, una per tipo. */
public final class ProofVerifiers {

    private final Map<VerificationType, ProofVerifier> byType = new EnumMap<>(VerificationType.class);

    public ProofVerifiers(Collection<? extends ProofVerifier> verifiers) {
        for (ProofVerifier verifier : verifiers) {
            if (byType.put(verifier.supports(), verifier) != null) {
                throw new IllegalArgumentException("duplicate verifier for " + verifier.supports());
            }
        }
        for (VerificationType type : VerificationType.values()) {
            if (!byType.containsKey(type)) {
                throw new IllegalArgumentException("missing verifier for " + type);
            }
        }
    }

    public static ProofVerifiers defaults() {
        return new ProofVerifiers(List.of(new AutoTextVerifier(), new ReviewVerifier()));
    }

    public ProofVerifier forType(VerificationType type) {
        return byType.get(type);
    }
}
