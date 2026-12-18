# SideQuest

Applicazione web per creare, scoprire e completare missioni esplorative sul territorio.

- **Gruppo:** 2627_024, individuale, consegna ordinaria
- **Componente:** Federico Caiazzo, matricola N86004990
- **Progetto:** integrato, Tecnologie Web e Ingegneria del Software (Università di Napoli Federico II, a.a. 2026/27)
- **Requisiti:** nucleo R01–R06 e pacchetto E (R19, R20)

## Funzionalità realizzate

| Requisito | Cosa fa |
|---|---|
| R01 Account e profilo | Registrazione, login e logout; profilo modificabile; area admin per ruoli e disabilitazione degli account |
| R02 Missioni | Editor con obiettivi, punti e luogo sulla mappa; missioni ordinarie o segrete a tempo; bozza, pubblicata, archiviata |
| R03 Esplorazione | Elenco e mappa delle missioni, ricerca e filtri, anche senza login; gli obiettivi segreti restano nascosti |
| R04 Accettazione e timer | Accettazione delle missioni; scadenza fissata dal server, che non riparte ricaricando la pagina |
| R05 Prove e completamento | Prove a risposta automatica o con foto approvate dall'autore; esiti e punteggio |
| R06 Area personale e notifiche | Punti, missioni in corso e concluse; notifiche in tempo reale |
| R19 Percorsi | Percorsi di 2–10 missioni in ordine, con tappe sbloccate una alla volta |
| R20 Missioni vicine | Missioni ordinate per distanza dalla posizione del dispositivo o da un punto sulla mappa |

## Tecnologie

- **Back-end:** Java 21, Spring Boot 3.5 (Web, Data JPA, Security), Flyway, PostgreSQL 17
- **Front-end:** Angular 22, Leaflet e OpenStreetMap, servito da nginx
- **Infrastruttura:** Docker Compose
- **Test:** JUnit 5, Testcontainers, Vitest, Playwright

## Prerequisiti

Docker Desktop, oppure Docker Engine con Compose v2. Per avviare l'applicazione e i test end-to-end non serve altro. I test di back-end e front-end si eseguono fuori da Docker: richiedono JDK 21 e Node.js 22.22 o 24.15 (o successivi).

## Avvio

```bash
docker compose up --build
```

L'applicazione è su <http://localhost:8081>. La documentazione delle API (Swagger UI) è su <http://localhost:8081/api/swagger-ui.html>.

**Configurazione.** Senza file `.env` vengono usati valori di default adatti all'uso locale. Per cambiarli, copia `.env.example` in `.env` e modifica i valori.

## Dati dimostrativi

All'avvio il profilo `demo` popola il database, se è vuoto, con:
- gli account qui sotto;
- missioni a Napoli e in altre città;
- due percorsi;
- partecipazioni con tutti gli esiti.

Tutti gli account hanno la password `SideQuest!2026`.

| Email | Ruolo |
|---|---|
| giulia.esposito@sidequest.test | USER |
| marco.russo@sidequest.test | USER |
| anna.romano@sidequest.test | USER |
| luca.ferrari@sidequest.test | ADMIN |

Le risposte degli obiettivi automatici delle missioni demo sono nel seeder (`backend/src/main/java/it/unina/sidequest/demo`).

## Test

**Back-end** (unità e integrazione; serve Docker attivo per Testcontainers):

```bash
cd backend && ./mvnw verify
```

**Front-end:**

```bash
cd frontend && npm ci && npx ng test --watch=false
```

**End-to-end** (Playwright, su uno stack Docker separato che non tocca i dati della demo):

```bash
sh e2e/run-isolated.sh                                          # Linux / macOS
powershell -ExecutionPolicy Bypass -File e2e\run-isolated.ps1   # Windows
```

## Documentazione

- [docs/scheda/scheda-sintetica.pdf](docs/scheda/scheda-sintetica.pdf): scheda sintetica del progetto.
- [docs/ASSUNZIONI.md](docs/ASSUNZIONI.md): assunzioni e decisioni di progetto.
- [docs/api/openapi.json](docs/api/openapi.json): specifica OpenAPI.
