package it.unina.sidequest.exploration.api;

import it.unina.sidequest.common.config.PublicEndpoints;
import org.springframework.stereotype.Component;

import java.util.List;

/** Percorsi (R19) e missioni vicine (R20) si consultano anche senza login. */
@Component
class ExplorationPublicEndpoints implements PublicEndpoints {

    @Override
    public List<String> publicGetPatterns() {
        return List.of("/api/missions/nearby", "/api/paths", "/api/paths/{id:\\d+}");
    }
}
