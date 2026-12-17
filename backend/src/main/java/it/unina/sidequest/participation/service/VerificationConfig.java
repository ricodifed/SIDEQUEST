package it.unina.sidequest.participation.service;

import it.unina.sidequest.participation.domain.verification.ProofVerifiers;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Le strategie di verifica restano classi di dominio senza Spring; qui si assemblano. */
@Configuration
public class VerificationConfig {

    @Bean
    public ProofVerifiers proofVerifiers() {
        return ProofVerifiers.defaults();
    }
}
