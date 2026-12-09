package it.unina.sidequest;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.scheduling.annotation.EnableScheduling;

// Gli utenti stanno nel database e l'autenticazione passa dal cookie JWT: niente utente in memoria
// generato da Spring Boot (che stamperebbe una password casuale nei log).
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@EnableScheduling
public class SideQuestApplication {

    public static void main(String[] args) {
        SpringApplication.run(SideQuestApplication.class, args);
    }
}
