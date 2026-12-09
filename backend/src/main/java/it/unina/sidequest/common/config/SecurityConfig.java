package it.unina.sidequest.common.config;

import it.unina.sidequest.auth.security.JwtCookieAuthenticationFilter;
import it.unina.sidequest.auth.security.JwtService;
import it.unina.sidequest.auth.security.ProblemJsonWriter;
import it.unina.sidequest.auth.security.SecurityProperties;
import it.unina.sidequest.auth.security.SessionCookies;
import it.unina.sidequest.user.repository.UserRepository;
import jakarta.servlet.DispatcherType;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;

import java.util.List;

/**
 * Sicurezza stateless: nessuna sessione HTTP, l'identita' arriva dal JWT nel cookie
 * {@code SQ_SESSION} letto da {@link JwtCookieAuthenticationFilter}.
 *
 * <p>Qui c'e' il primo livello di controllo (autenticato / ruolo per prefisso di URL).
 * I controlli fini (proprietario della missione, partecipante, autore) stanno nei service.
 *
 * <p>CSRF: il token di Spring e' disattivato perche' il cookie e' {@code SameSite=Strict}
 * e front-end e API hanno la stessa origine (vedi docs/ASSUNZIONI.md, S1-S4).
 */
@Configuration
@EnableMethodSecurity
@EnableConfigurationProperties(SecurityProperties.class)
public class SecurityConfig {

    @Bean
    // CSRF: protezione affidata al cookie SameSite=Strict con front-end e API sulla stessa origine;
    // decisione e rischio residuo documentati in docs/ASSUNZIONI.md (S1-S4).
    @SuppressWarnings("java:S4502")
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtService jwtService, UserRepository users,
                                                   SessionCookies cookies, ProblemJsonWriter problems,
                                                   List<PublicEndpoints> extensions) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(problems.unauthorized())
                        .accessDeniedHandler(problems.forbidden()))
                .addFilterBefore(new JwtCookieAuthenticationFilter(jwtService, users, cookies),
                        AnonymousAuthenticationFilter.class)
                .authorizeHttpRequests(auth -> auth
                        // Dispatch interni (stream SSE gia' autorizzato all'apertura, pagine di errore)
                        .dispatcherTypeMatchers(DispatcherType.ASYNC, DispatcherType.ERROR).permitAll()
                        // Infrastruttura e documentazione
                        .requestMatchers("/actuator/health/**", "/api/v3/api-docs/**",
                                "/api/swagger-ui/**", "/api/swagger-ui.html").permitAll()
                        // Sessione
                        .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login",
                                "/api/auth/logout").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/auth/session", "/api/auth/nickname-availability").permitAll()
                        // Esplorazione pubblica (R03)
                        .requestMatchers(HttpMethod.GET, "/api/missions", "/api/missions/map",
                                "/api/missions/{id:\\d+}").permitAll()
                        // Endpoint pubblici dichiarati dai moduli opzionali (vedi PublicEndpoints)
                        .requestMatchers(HttpMethod.GET, extraPublicGets(extensions)).permitAll()
                        // Amministrazione
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated());
        return http.build();
    }

    private static String[] extraPublicGets(List<PublicEndpoints> extensions) {
        String[] patterns = extensions.stream().flatMap(e -> e.publicGetPatterns().stream()).toArray(String[]::new);
        // requestMatchers non accetta un elenco vuoto: senza moduli opzionali resta una regola innocua.
        return patterns.length > 0 ? patterns : new String[]{"/api/v3/api-docs"};
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
