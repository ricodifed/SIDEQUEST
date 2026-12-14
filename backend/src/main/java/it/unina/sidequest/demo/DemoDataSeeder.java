package it.unina.sidequest.demo;

import it.unina.sidequest.mission.domain.Mission;
import it.unina.sidequest.mission.repository.MissionRepository;
import it.unina.sidequest.user.domain.Role;
import it.unina.sidequest.user.domain.User;
import it.unina.sidequest.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Crea gli account e le missioni dimostrative documentati nel README. Attivo solo con il profilo
 * "demo" ed idempotente: a ogni avvio crea soltanto gli account che mancano, le missioni di Napoli
 * solo se il database non ne contiene ancora, e quelle fuori Napoli se manca il loro titolo.
 * Le password sono credenziali di test pubbliche, non segreti.
 */
@Component
@Profile("demo")
@Order(10)
public class DemoDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    record DemoAccount(String email, String nickname, String firstName, String lastName, String bio, Role role) {
    }

    static final List<DemoAccount> ACCOUNTS = List.of(
            new DemoAccount("giulia.esposito@sidequest.test", "giulia.esposito", "Giulia", "Esposito",
                    "Fotografa per passione, cammino per i vicoli di Napoli.", Role.USER),
            new DemoAccount("marco.russo@sidequest.test", "marco.russo", "Marco", "Russo",
                    "Appassionato di storia e di enigmi.", Role.USER),
            new DemoAccount("anna.romano@sidequest.test", "anna.romano", "Anna", "Romano", null, Role.USER),
            new DemoAccount("luca.ferrari@sidequest.test", "luca.ferrari", "Luca", "Ferrari", null, Role.ADMIN));

    private final UserRepository users;
    private final MissionRepository missions;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    /** Credenziale di test pubblica (documentata nel README), configurabile con DEMO_PASSWORD. */
    private final String demoPassword;

    public DemoDataSeeder(UserRepository users, MissionRepository missions, PasswordEncoder passwordEncoder,
                          Clock clock, @Value("${sidequest.demo.password}") String demoPassword) {
        this.demoPassword = demoPassword;
        this.users = users;
        this.missions = missions;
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
                User user = new User(account.email(), account.nickname(),
                        passwordEncoder.encode(demoPassword), account.role(), now);
                user.updateProfile(account.nickname(), account.firstName(), account.lastName(), account.bio(), now);
                users.save(user);
                created++;
            }
        }
        log.info("Demo seed: {} account creati, {} gia' presenti", created, ACCOUNTS.size() - created);

        User explorer = users.findByEmail("giulia.esposito@sidequest.test").orElseThrow();
        User wanderer = users.findByEmail("marco.russo@sidequest.test").orElseThrow();
        if (missions.count() == 0) {
            missions.saveAll(DemoMissions.build(explorer, wanderer, now));
            log.info("Demo seed: missioni dimostrative create");
        }
        // Aggiunte dopo: si creano per titolo, cosi' arrivano anche nei database della demo gia' popolati.
        User curator = users.findByEmail("anna.romano@sidequest.test").orElseThrow();
        Set<String> titles = missions.findAll().stream().map(Mission::getTitle).collect(Collectors.toSet());
        List<Mission> missing = DemoMissions.outsideNaples(curator, explorer, wanderer, now).stream()
                .filter(m -> !titles.contains(m.getTitle())).toList();
        if (!missing.isEmpty()) {
            missions.saveAll(missing);
            log.info("Demo seed: {} missioni fuori Napoli create", missing.size());
        }
    }
}
