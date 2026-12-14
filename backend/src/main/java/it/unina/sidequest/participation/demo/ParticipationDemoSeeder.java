package it.unina.sidequest.participation.demo;

import it.unina.sidequest.mission.domain.Mission;
import it.unina.sidequest.mission.domain.Objective;
import it.unina.sidequest.mission.repository.MissionRepository;
import it.unina.sidequest.participation.domain.Participation;
import it.unina.sidequest.participation.domain.Proof;
import it.unina.sidequest.participation.domain.verification.ProofVerifiers;
import it.unina.sidequest.participation.repository.ParticipationRepository;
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
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Partecipazioni dimostrative: le missioni demo risultano gia' svolte da altri utenti, con esiti diversi
 * (completate, scadute, abbandonate, in attesa di revisione). Cosi' area personale, revisioni, notifiche e
 * percorsi mostrano subito dati realistici.
 *
 * <p>Tutto passa dai metodi del dominio, come farebbero le richieste reali: stesse regole di accettazione, stessa
 * verifica delle prove, stesso calcolo del punteggio e della scadenza. Gli istanti sono nel passato recente.
 * Ogni caso si crea solo se quell'utente non ha ancora partecipato a quella missione: cosi' i casi aggiunti in
 * seguito arrivano anche nei database della demo gia' popolati, senza duplicare gli altri.
 */
@Component
@Profile("demo")
@Order(15)
public class ParticipationDemoSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ParticipationDemoSeeder.class);

    static final String MURALS = "I murales dei Quartieri Spagnoli";
    static final String CASTLE = "L'enigma di Castel dell'Ovo";
    static final String SUNSET = "Tramonto segreto sul lungomare";
    static final String HISTORIC = "Tre tappe nel centro storico";
    static final String HAIKU = "Sfida creativa: un haiku sulla citta'";
    static final String POMPEII = "Una giornata nel Foro di Pompei";

    private final ParticipationRepository participations;
    private final MissionRepository missions;
    private final UserRepository users;
    private final ProofVerifiers verifiers;
    private final Clock clock;

    private Map<String, Mission> missionsByTitle;

    public ParticipationDemoSeeder(ParticipationRepository participations, MissionRepository missions,
                                   UserRepository users, ProofVerifiers verifiers, Clock clock) {
        this.participations = participations;
        this.missions = missions;
        this.users = users;
        this.verifiers = verifiers;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        missionsByTitle = missions.findAll().stream()
                .collect(Collectors.toMap(Mission::getTitle, Function.identity(), (a, b) -> a));
        if (!missionsByTitle.keySet().containsAll(List.of(MURALS, CASTLE, SUNSET, HISTORIC, HAIKU, POMPEII))) {
            return;
        }
        User giulia = user("giulia.esposito@sidequest.test");
        User marco = user("marco.russo@sidequest.test");
        User anna = user("anna.romano@sidequest.test");
        if (giulia == null || marco == null || anna == null) {
            return;
        }
        Instant now = clock.instant();

        // Anna risolve l'enigma di Marco: due risposte giuste, missione completata da sola (40 punti).
        Instant t = now.minus(Duration.ofDays(3));
        if (fresh(CASTLE, anna)) {
            Participation castle = accept(CASTLE, anna, t);
            proof(castle, "Il poeta della leggenda", "Virgilio", t.plus(Duration.ofMinutes(12)));
            proof(castle, "Il borgo", "Marinari", t.plus(Duration.ofMinutes(18)));
            participations.save(castle);
        }

        // Marco fa i murales di Giulia: lei approva la foto, lui chiude con i soli obbligatori (50 punti).
        t = now.minus(Duration.ofDays(2));
        if (fresh(MURALS, marco)) {
            Participation murals = accept(MURALS, marco, t);
            proof(murals, "Fotografa il murale di Maradona",
                    "Foto scattata in via Emanuele De Deo: il murale occupa tutta la facciata.", t.plus(Duration.ofMinutes(20)));
            proof(murals, "Di che colore e' la maglia nel murale?", "azzurro", t.plus(Duration.ofMinutes(24)));
            review(murals, "Fotografa il murale di Maradona", true, "Inquadratura perfetta, grazie!", t.plus(Duration.ofHours(2)));
            murals.complete(t.plus(Duration.ofHours(3)));
            participations.save(murals);
        }

        // Anna sbaglia la risposta sui murales e abbandona.
        t = now.minus(Duration.ofDays(1)).minus(Duration.ofHours(4));
        if (fresh(MURALS, anna)) {
            Participation muralsAnna = accept(MURALS, anna, t);
            proof(muralsAnna, "Di che colore e' la maglia nel murale?", "rosso", t.plus(Duration.ofMinutes(15)));
            muralsAnna.abandon(t.plus(Duration.ofMinutes(30)));
            participations.save(muralsAnna);
        }

        // Anna accetta il tramonto segreto (20 minuti) ma fa solo l'obiettivo facoltativo: missione scaduta.
        t = now.minus(Duration.ofDays(2)).minus(Duration.ofHours(6));
        if (fresh(SUNSET, anna)) {
            Participation sunset = accept(SUNSET, anna, t);
            proof(sunset, "Parola d'ordine", "Comunale", t.plus(Duration.ofMinutes(6)));
            sunset.applyDeadline(now);
            participations.save(sunset);
        }

        // Giulia supera la prima tappa del centro storico, sbaglia la seconda e il tempo finisce: scaduta.
        t = now.minus(Duration.ofDays(1));
        if (fresh(HISTORIC, giulia)) {
            Participation historic = accept(HISTORIC, giulia, t);
            proof(historic, "Prima tappa", "Chiara", t.plus(Duration.ofMinutes(10)));
            proof(historic, "Seconda tappa", "San Gennaro", t.plus(Duration.ofMinutes(28)));
            historic.applyDeadline(now);
            participations.save(historic);
        }

        // Giulia scrive un haiku e Marco lo approva: completata (25 punti).
        t = now.minus(Duration.ofDays(2)).minus(Duration.ofHours(2));
        if (fresh(HAIKU, giulia)) {
            Participation haiku = accept(HAIKU, giulia, t);
            proof(haiku, "Il tuo haiku", "Sale dal golfo\nil vento sui panni stesi.\nVicoli in festa.", t.plus(Duration.ofHours(1)));
            review(haiku, "Il tuo haiku", true, "Bellissimo, mi ha ricordato Forcella.", t.plus(Duration.ofHours(5)));
            participations.save(haiku);
        }

        // Anna ha appena inviato il suo haiku: aspetta la revisione di Marco (si vede in "Prove da revisionare").
        t = now.minus(Duration.ofHours(3));
        if (fresh(HAIKU, anna)) {
            Participation haikuAnna = accept(HAIKU, anna, t);
            proof(haikuAnna, "Il tuo haiku", "Pizza fumante,\nun clacson sul lungomare.\nNapoli si sveglia.", t.plus(Duration.ofMinutes(20)));
            participations.save(haikuAnna);
        }

        // Giulia e' a Pompei: ha risposto alla domanda, la foto aspetta Marco. Nel catalogo la missione e' "In corso".
        t = now.minus(Duration.ofHours(1));
        if (fresh(POMPEII, giulia)) {
            Participation pompeii = accept(POMPEII, giulia, t);
            proof(pompeii, "Il vulcano", "Vesuvio", t.plus(Duration.ofMinutes(9)));
            proof(pompeii, "Fotografa un calco o un affresco", "L'affresco della Villa dei Misteri, sullo sfondo rosso.",
                    t.plus(Duration.ofMinutes(25)));
            participations.save(pompeii);
        }

        log.info("Demo seed: partecipazioni dimostrative pronte");
    }

    /** Il caso manca: quell'utente non ha mai accettato quella missione. */
    private boolean fresh(String title, User participant) {
        return participations.findStatusesByMissionAndParticipant(missionsByTitle.get(title).getId(), participant.getId())
                .isEmpty();
    }

    private User user(String email) {
        return users.findByEmail(email).orElse(null);
    }

    private Participation accept(String title, User participant, Instant at) {
        Participation participation = Participation.accept(missionsByTitle.get(title), participant, List.of(), at);
        participations.saveAndFlush(participation);
        participation.markAccepted();
        return participation;
    }

    private void proof(Participation participation, String objective, String text, Instant at) {
        participation.submitProof(objective(participation, objective), new Proof(text, null), verifiers, at);
    }

    private void review(Participation participation, String objective, boolean approved, String note, Instant at) {
        participation.review(objective(participation, objective), approved, note, at);
    }

    private static Objective objective(Participation participation, String title) {
        return participation.getMission().getObjectives().stream()
                .filter(o -> o.getTitle().equals(title))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Obiettivo demo mancante: " + title));
    }
}
