package it.unina.sidequest.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.Duration;

/**
 * Unica sorgente del tempo per tutta l'applicazione. Il timer delle missioni segrete
 * legge sempre da qui, mai dal client; nei test il Clock si sostituisce con uno fisso.
 */
@Configuration
public class TimeConfig {

    @Bean
    public Clock clock() {
        // Millisecondi: PostgreSQL salva i microsecondi, Java ha i nanosecondi. Con questa
        // risoluzione l'istante restituito al client e' identico a quello riletto dal database.
        return Clock.tick(Clock.systemUTC(), Duration.ofMillis(1));
    }
}
