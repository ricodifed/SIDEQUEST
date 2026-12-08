package it.unina.sidequest.common.config;

import it.unina.sidequest.auth.security.SessionCookies;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Documentazione OpenAPI 3 generata da springdoc (Swagger UI su /api/swagger-ui.html).
 * La sessione e' un cookie HttpOnly: dalla Swagger UI basta eseguire prima POST /api/auth/login,
 * il browser allega il cookie alle chiamate successive.
 */
@Configuration
public class OpenApiConfig {

    private static final String SESSION_SCHEME = "sessionCookie";

    @Bean
    public OpenAPI sideQuestOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("SideQuest API")
                        .version("1.0.0")
                        .description("""
                                API REST di SideQuest: account, missioni, esplorazione, partecipazioni con timer \
                                lato server, prove, notifiche (anche in tempo reale via Server-Sent Events).

                                **Autenticazione**: `POST /api/auth/login` imposta il cookie HttpOnly `SQ_SESSION` \
                                (JWT con scadenza). Le operazioni riservate rispondono 401 senza sessione valida e 403 \
                                se l'utente non ha i permessi. Sono pubblici: registrazione, login, logout, sessione, \
                                catalogo delle missioni (elenco, mappa, dettaglio).

                                **Errori**: sempre in formato Problem Details (RFC 7807), con un campo `code` stabile \
                                e, per gli errori di validazione, `errors` (campo -> messaggio)."""))
                .servers(List.of(new Server().url("/").description("Stessa origine del front-end")))
                .components(new Components().addSecuritySchemes(SESSION_SCHEME, new SecurityScheme()
                        .type(SecurityScheme.Type.APIKEY)
                        .in(SecurityScheme.In.COOKIE)
                        .name(SessionCookies.NAME)
                        .description("Cookie HttpOnly impostato da POST /api/auth/login")))
                .addSecurityItem(new SecurityRequirement().addList(SESSION_SCHEME));
    }
}
