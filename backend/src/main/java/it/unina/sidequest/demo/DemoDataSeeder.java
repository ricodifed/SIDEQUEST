package it.unina.sidequest.demo;

import it.unina.sidequest.user.domain.Role;
import it.unina.sidequest.user.domain.User;
import it.unina.sidequest.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/**
 * Crea gli account dimostrativi documentati nel README. Attivo solo con il profilo
 * "demo" ed idempotente: a ogni avvio crea soltanto gli account che mancano.
 * Le password sono credenziali di test pubbliche, non segreti.
 */
@Component
@Profile("demo")
public class DemoDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    static final String DEMO_PASSWORD = "SideQuest!2026";

    record DemoAccount(String email, String nickname, Role role) {
    }

    static final List<DemoAccount> ACCOUNTS = List.of(
            new DemoAccount("user@sidequest.test", "esploratore", Role.USER),
            new DemoAccount("user2@sidequest.test", "viandante", Role.USER),
            new DemoAccount("moderator@sidequest.test", "moderatore", Role.MODERATOR),
            new DemoAccount("admin@sidequest.test", "admin", Role.ADMIN));

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public DemoDataSeeder(UserRepository users, PasswordEncoder passwordEncoder, Clock clock) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Instant now = clock.instant();
        int created = 0;
        for (DemoAccount account : ACCOUNTS) {
            if (!users.existsByEmail(account.email())) {
                users.save(new User(account.email(), account.nickname(),
                        passwordEncoder.encode(DEMO_PASSWORD), account.role(), now));
                created++;
            }
        }
        log.info("Demo seed: {} account creati, {} gia' presenti", created, ACCOUNTS.size() - created);
    }
}
