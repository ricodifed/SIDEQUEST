package it.unina.sidequest.exploration.demo;

import it.unina.sidequest.exploration.domain.Path;
import it.unina.sidequest.exploration.repository.PathRepository;
import it.unina.sidequest.mission.domain.Mission;
import it.unina.sidequest.mission.repository.MissionRepository;
import it.unina.sidequest.user.domain.User;
import it.unina.sidequest.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Percorsi dimostrativi (R19), creati dopo le missioni demo del nucleo e solo se non ce ne sono.
 * Vive nel pacchetto: il seeder del nucleo non sa nulla dei percorsi.
 */
@Component
@Profile("demo")
@Order(20)
public class ExplorationDemoSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ExplorationDemoSeeder.class);

    private final PathRepository paths;
    private final MissionRepository missions;
    private final UserRepository users;
    private final Clock clock;

    public ExplorationDemoSeeder(PathRepository paths, MissionRepository missions, UserRepository users, Clock clock) {
        this.paths = paths;
        this.missions = missions;
        this.users = users;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (paths.count() > 0) {
            return;
        }
        Optional<User> curator = users.findByEmail("anna.romano@sidequest.test");
        Map<String, Mission> byTitle = missions.findAll().stream()
                .collect(Collectors.toMap(Mission::getTitle, Function.identity(), (a, b) -> a));
        List<Mission> walk = pick(byTitle, "L'enigma di Castel dell'Ovo", "I murales dei Quartieri Spagnoli",
                "Sfida creativa: un haiku sulla citta'");
        List<Mission> timed = pick(byTitle, "Tramonto segreto sul lungomare", "Tre tappe nel centro storico");
        if (curator.isEmpty() || walk.size() < 3 || timed.size() < 2) {
            return;
        }
        Instant now = clock.instant();
        Path first = Path.draft(curator.get(), "Napoli in tre tappe",
                "Dal mare ai vicoli: un enigma, i murales e un haiku per chiudere la giornata.", walk, now);
        first.publish(now);
        Path second = Path.draft(curator.get(), "Sfide a tempo sul golfo",
                "Due missioni segrete da completare una dopo l'altra, cronometro alla mano.", timed, now);
        second.publish(now);
        paths.saveAll(List.of(first, second));
        log.info("Demo seed: percorsi dimostrativi creati");
    }

    private static List<Mission> pick(Map<String, Mission> byTitle, String... titles) {
        return Arrays.stream(titles).map(byTitle::get).filter(Objects::nonNull).toList();
    }
}
