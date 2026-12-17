package it.unina.sidequest.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.Duration;

/** Unica sorgente del tempo per tutta l'applicazione. */
@Configuration
public class TimeConfig {

    @Bean
    public Clock clock() {
        // Millisecondi: PostgreSQL salva i microsecondi, Java ha i nanosecondi.
        return Clock.tick(Clock.systemUTC(), Duration.ofMillis(1));
    }
}
