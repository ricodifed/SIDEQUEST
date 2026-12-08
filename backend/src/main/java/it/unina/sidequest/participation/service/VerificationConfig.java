package it.unina.sidequest.participation.service;

import it.unina.sidequest.participation.domain.verification.AutoTextVerifier;
import it.unina.sidequest.participation.domain.verification.ProofVerifiers;
import it.unina.sidequest.participation.domain.verification.ReviewVerifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Le strategie di verifica restano classi di dominio senza Spring; qui si assemblano.
 * Un nuovo tipo di verifica = una nuova classe che implementa ProofVerifier, aggiunta a questa lista.
 */
@Configuration
public class VerificationConfig {

    @Bean
    public ProofVerifiers proofVerifiers() {
        return new ProofVerifiers(List.of(new AutoTextVerifier(), new ReviewVerifier()));
    }
}
