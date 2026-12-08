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
