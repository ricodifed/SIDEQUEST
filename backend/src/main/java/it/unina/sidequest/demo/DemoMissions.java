package it.unina.sidequest.demo;

import it.unina.sidequest.mission.domain.GeoPoint;
import it.unina.sidequest.mission.domain.Mission;
import it.unina.sidequest.mission.domain.MissionCategory;
import it.unina.sidequest.mission.domain.MissionContent;
import it.unina.sidequest.mission.domain.MissionMode;
import it.unina.sidequest.mission.domain.ObjectiveSpec;
import it.unina.sidequest.mission.domain.VerificationType;
import it.unina.sidequest.user.domain.User;

import java.time.Instant;
import java.util.List;

/**
 * Missioni dimostrative a Napoli. Luoghi e prove sono simulati: nessuno deve spostarsi
 * per provarle. Le risposte AUTO sono documentate nel README per la demo.
 */
final class DemoMissions {

    private DemoMissions() {
    }

    static List<Mission> build(User explorer, User wanderer, Instant now) {
        Mission murals = published(explorer, now, new MissionContent(
                "I murales dei Quartieri Spagnoli",
                "Una passeggiata tra i vicoli alla ricerca dei murales piu' famosi del quartiere.",
                MissionCategory.CULTURE, MissionMode.ORDINARY, null,
                new GeoPoint(40.8417, 14.2468), "Quartieri Spagnoli",
                "Adatta a tutti. Rispetta i residenti e non fotografare persone senza permesso.",
                List.of(
                        review("Fotografa il murale di Maradona", 30, true),
                        auto("Di che colore e' la maglia nel murale?", "Quale colore domina la maglia dipinta? Rispondi con una parola.",
                                20, true, "azzurro"),
                        review("Trova un murale che ti piace e raccontalo", 10, false))));

        Mission castle = published(wanderer, now, new MissionContent(
                "L'enigma di Castel dell'Ovo",
                "Un indovinello legato alla leggenda dell'uovo custodito nelle fondamenta del castello.",
                MissionCategory.PUZZLE, MissionMode.ORDINARY, null,
                new GeoPoint(40.8281, 14.2475), "Castel dell'Ovo", null,
                List.of(
                        auto("Il poeta della leggenda", "Secondo la leggenda quale poeta nascose l'uovo nel castello? Solo il nome.",
                                25, true, "virgilio"),
                        auto("Il borgo", "Borgo ... : completa il nome del borgo ai piedi del castello con una parola.",
                                15, false, "marinari"))));

        Mission sunset = published(explorer, now, new MissionContent(
                "Tramonto segreto sul lungomare",
                "Una sfida fotografica a tempo: gli obiettivi si svelano solo quando accetti.",
                MissionCategory.PHOTOGRAPHY, MissionMode.TIMED_SECRET, 20,
                new GeoPoint(40.8320, 14.2390), "Lungomare Caracciolo",
                "Serve uno smartphone con fotocamera.",
                List.of(
                        review("Il Vesuvio al tramonto", 40, true),
                        review("Un riflesso sull'acqua", 20, true),
                        auto("Parola d'ordine", "Il parco lungo la riviera si chiama Villa ... : completa con una parola.",
                                10, false, "comunale"))));

        Mission historic = published(wanderer, now, new MissionContent(
                "Tre tappe nel centro storico",
                "Un piccolo percorso a tempo con tre tappe da scoprire una dopo l'altra.",
                MissionCategory.EXPLORATION, MissionMode.TIMED_SECRET, 45,
                new GeoPoint(40.8500, 14.2580), "Spaccanapoli", null,
                List.of(
                        auto("Prima tappa", "Quale santa da' il nome al monastero con il chiostro maiolicato? Solo il nome.",
                                20, true, "chiara"),
                        auto("Seconda tappa", "A chi e' dedicata la guglia di piazza del Gesu'? Rispondi con una parola.",
                                20, true, "immacolata"),
                        review("Terza tappa", 30, true))));

        Mission haiku = published(wanderer, now, new MissionContent(
                "Sfida creativa: un haiku sulla citta'",
                "Scrivi un haiku (5-7-5 sillabe) ispirato a un luogo della tua citta'.",
                MissionCategory.CREATIVE, MissionMode.ORDINARY, null, null, null, null,
                List.of(review("Il tuo haiku", 25, true))));

        Mission draft = Mission.draft(explorer, new MissionContent(
                "Bozza: caccia al tesoro al Vomero",
                "Missione ancora in preparazione, visibile solo all'autore.",
                MissionCategory.EXPLORATION, MissionMode.ORDINARY, null,
                new GeoPoint(40.8433, 14.2300), "Vomero", null,
                List.of(review("Prima tappa da definire", 10, true))), now);

        return List.of(murals, castle, sunset, historic, haiku, draft);
    }

    /**
     * Missioni lontane da Napoli, per provare "Vicino a me": Pompei e Caserta stanno a circa 25 km, Roma, Firenze e
     * Milano molto oltre il raggio massimo di 50 km.
     */
    static List<Mission> outsideNaples(User curator, User explorer, User wanderer, Instant now) {
        Mission pompeii = published(wanderer, now, new MissionContent(
                "Una giornata nel Foro di Pompei",
                "Tra templi e botteghe della citta' sepolta dal Vesuvio: osserva, rispondi e scatta.",
                MissionCategory.CULTURE, MissionMode.ORDINARY, null,
                new GeoPoint(40.7490, 14.4848), "Scavi di Pompei", "Serve il biglietto d'ingresso agli scavi.",
                List.of(
                        auto("Il vulcano", "Quale vulcano seppelli' la citta' nel 79 d.C.? Una parola.", 15, true, "vesuvio"),
                        review("Fotografa un calco o un affresco", 25, true))));

        Mission caserta = published(explorer, now, new MissionContent(
                "La cascata segreta della Reggia",
                "Una sfida fotografica a tempo nel parco della Reggia di Caserta: gli obiettivi si svelano all'accettazione.",
                MissionCategory.PHOTOGRAPHY, MissionMode.TIMED_SECRET, 30,
                new GeoPoint(41.0732, 14.3270), "Reggia di Caserta", null,
                List.of(
                        review("La Grande Cascata", 30, true),
                        auto("Il mito", "Quale dea, sorpresa al bagno, trasforma Atteone in cervo? Una parola.", 15, false, "diana"))));

        Mission rome = published(curator, now, new MissionContent(
                "Il buco della serratura dell'Aventino",
                "Una porta famosa per cio' che si vede attraverso la sua serratura.",
                MissionCategory.EXPLORATION, MissionMode.ORDINARY, null,
                new GeoPoint(41.8833, 12.4787), "Piazza dei Cavalieri di Malta, Roma", null,
                List.of(
                        auto("Cosa si vede", "Quale cupola compare in fondo al viale, nella serratura? Due parole.",
                                20, true, "san pietro"),
                        review("Il giardino degli Aranci", 10, false))));

        Mission florence = published(curator, now, new MissionContent(
                "Il Porcellino del Mercato Nuovo",
                "Una tradizione fiorentina che porta fortuna a chi torna in citta'.",
                MissionCategory.CULTURE, MissionMode.ORDINARY, null,
                new GeoPoint(43.7697, 11.2540), "Loggia del Mercato Nuovo, Firenze", null,
                List.of(
                        auto("Il gesto", "Cosa si strofina del cinghiale di bronzo per avere fortuna? Una parola.",
                                15, true, "naso"),
                        review("La moneta", 10, false))));

        Mission milan = published(curator, now, new MissionContent(
                "L'enigma della Galleria",
                "Un indovinello sul mosaico al centro della Galleria Vittorio Emanuele II.",
                MissionCategory.PUZZLE, MissionMode.ORDINARY, null,
                new GeoPoint(45.4659, 9.1900), "Galleria Vittorio Emanuele II, Milano", null,
                List.of(
                        auto("L'animale", "Su quale animale del mosaico si gira sul tallone per fortuna? Una parola.",
                                20, true, "toro"))));

        return List.of(pompeii, caserta, rome, florence, milan);
    }

    private static Mission published(User author, Instant now, MissionContent content) {
        Mission mission = Mission.draft(author, content, now);
        mission.publish(now);
        return mission;
    }

    private static ObjectiveSpec auto(String title, String description, int points, boolean mandatory, String answer) {
        return new ObjectiveSpec(title, description, points, mandatory, VerificationType.AUTO, answer);
    }

    private static ObjectiveSpec review(String title, int points, boolean mandatory) {
        return new ObjectiveSpec(title, null, points, mandatory, VerificationType.REVIEW, null);
    }
}
