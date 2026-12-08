package it.unina.sidequest.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Unica sorgente del tempo per tutta l'applicazione. Il timer delle missioni segrete
 * legge sempre da qui, mai dal client; nei test il Clock si sostituisce con uno fisso.
 */
@Configuration
public class TimeConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
