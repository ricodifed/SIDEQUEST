# SideQuest

Applicazione web per creare, scoprire e completare piccole missioni sul territorio.
Progetto integrato di Tecnologie Web e Ingegneria del Software, Università di Napoli Federico II, a.a. 2026/27 – gruppo **2627_024** (individuale, consegna ordinaria): nucleo R01–R06 e pacchetto E con R19 e R20.

> Nucleo comune **R01–R06** completo, con i requisiti trasversali di Tecnologie Web e Ingegneria del Software. I pacchetti opzionali non sono ancora realizzati.

## Funzionalità realizzate

- **R01 – Account, accesso, profilo**
  - Registrazione, login e logout. La sessione è un JWT in un cookie `HttpOnly`, `SameSite=Strict`: il token non è leggibile da JavaScript.
  - Profilo personale: nickname, nome, cognome e presentazione modificabili. Il nickname è unico (senza distinzione tra maiuscole e minuscole): la disponibilità si verifica mentre si scrive, in registrazione e nel profilo, e il server la ricontrolla al salvataggio.
  - Area amministrativa (solo ADMIN): ricerca utenti, cambio ruolo (USER, ADMIN), disabilitazione degli account. Ruolo e abilitazione valgono subito, anche per le sessioni già aperte.
  - Errori delle API in formato Problem Details (RFC 7807), con un codice stabile e gli errori per campo.
- **R02 – Creazione e pubblicazione missioni**
  - Editor con titolo, presentazione, categoria, modalità ordinaria o segreta a tempo (durata 1–1440 minuti), condizioni, luogo facoltativo scelto su mappa Leaflet/OpenStreetMap (con un clic o cercando l'indirizzo: Invio o "Cerca sulla mappa", ricerca Nominatim fatta dal server) e da 1 a 20 obiettivi.
  - Ogni obiettivo ha punti, obbligatorietà e tipo di verifica: risposta automatica (con risposta attesa, mai mostrata ai partecipanti) o approvazione dell'autore.
  - Ciclo di vita bozza → pubblicata → archiviata. La modifica è bloccata appena qualcuno accetta la missione.
  - Pagina "Le mie missioni" con stato, numero di partecipanti e azioni.
- **R03 – Esplorazione e ricerca** (anche senza login)
  - Elenco e mappa interattiva (Leaflet + OpenStreetMap, con attribuzione) delle missioni pubblicate. Su schermi stretti si passa da una vista all'altra.
  - Ricerca per parola chiave, filtro per categoria e, per chi ha fatto l'accesso, filtro "solo quelle che posso accettare". I filtri stanno nell'URL, quindi una ricerca si può condividere.
  - Dettaglio pubblico: per le missioni segrete mostra solo la presentazione, la durata e il numero di obiettivi. Gli obiettivi non sono in nessuna risposta dell'API prima dell'accettazione, e un test lo verifica.
- **R04 – Accettazione e timer**
  - Un utente accetta una missione disponibile (non la propria). Per le segrete l'accettazione avvia il conto alla rovescia e svela gli obiettivi.
  - Scadenza fissata dal server all'accettazione (`accettata_il + durata`) e mai modificabile. Il tempo residuo lo calcola il server: ricaricare la pagina, cambiare dispositivo o spostare l'orologio locale non lo allungano, e un test d'integrazione lo verifica.
  - Le partecipazioni scadute si chiudono alla prima lettura e con un job schedulato ogni 30 secondi.
  - Pagine "Le mie partecipazioni" e dettaglio della partecipazione, con conto alla rovescia e abbandono.
- **R05 – Progressi, prove e completamento**
  - Il partecipante invia per ogni obiettivo una prova: testo e/o foto (PNG, JPEG o WebP, max 5 MB, formato controllato dal server leggendo il contenuto del file).
  - Obiettivi a risposta automatica: il server confronta la risposta senza distinguere maiuscole e spazi ai bordi; se è sbagliata si può riprovare.
  - Obiettivi approvati dall'autore: la prova va nella pagina "Revisioni" dell'autore, che la approva o la rifiuta con una nota.
  - Esiti distinti: completata, abbandonata, scaduta (più "in attesa di revisione" quando alla scadenza una prova obbligatoria inviata in tempo non è ancora stata valutata). Punteggio = somma dei punti degli obiettivi verificati; abbandonate e scadute valgono 0.
- **R06 – Area personale e notifiche**
  - Area personale con punti totali, missioni in corso e concluse, missioni create e ultime notifiche.
  - Notifiche per accettazione, prove da revisionare, esito della revisione, completamento, scadenza, abbandono e archiviazione. Arrivano in tempo reale (Server-Sent Events: campanella con contatore e avviso a comparsa) senza ricaricare la pagina, e restano consultabili nella pagina "Notifiche".

- **Pacchetto E – R19 Percorsi di missioni**
  - Un utente compone un percorso con 2–10 missioni pubblicate, nell'ordine voluto, e lo pubblica.
  - Il dettaglio mostra l'ordine, il progresso complessivo (barra e "N di M tappe completate") e lo stato di ogni tappa: sbloccata, bloccata, in corso, completata, ritirata. Una tappa si sblocca completando la precedente.
  - Due percorsi dimostrativi sono creati dal seeder.
- **Pacchetto E – R20 Missioni vicine**
  - Pagina "Vicino a me": su richiesta usa la posizione del dispositivo (Geolocation API); se il permesso è negato o non disponibile si sceglie il punto con un clic sulla mappa.
  - Il server ordina e filtra per distanza (Haversine) entro un raggio scelto (default 5 km); la mappa mostra il punto, il cerchio del raggio e le missioni.
- **Trasversali**
  - Interfaccia responsive (menu a tendina su mobile, elenco e mappa alternati su schermi stretti).
  - Errori delle API sempre in formato Problem Details con codice stabile; messaggi comprensibili nell'interfaccia, banner quando si è offline, pagina 404.
  - Intestazioni di sicurezza e Content Security Policy servite da nginx.

Le decisioni di progetto e i rischi residui sono in [docs/ASSUNZIONI.md](docs/ASSUNZIONI.md).

## Prerequisiti

- Docker Desktop (o Docker Engine con Compose v2)

Per sviluppare senza Docker servono anche JDK 21 e Node.js ≥ 24.15.

## Avvio rapido

```bash
docker compose up --build
```

Poi apri <http://localhost:8081>.

| Servizio | URL |
|---|---|
| Applicazione | <http://localhost:8081> |
| Swagger UI | <http://localhost:8081/api/swagger-ui.html> |
| OpenAPI JSON | <http://localhost:8081/api/v3/api-docs> |

Senza un file `.env` Compose usa valori di default adatti solo al locale. Per cambiarli: `cp .env.example .env` e modifica i valori.

## Account demo

Li crea il seeder del profilo `demo`, attivo per default in Compose.

| Email | Nome | Nickname | Ruolo | Password |
|---|---|---|---|---|
| giulia.esposito@sidequest.test | Giulia Esposito | giulia.esposito | USER | `SideQuest!2026` |
| marco.russo@sidequest.test | Marco Russo | marco.russo | USER | `SideQuest!2026` |
| anna.romano@sidequest.test | Anna Romano | anna.romano | USER | `SideQuest!2026` |
| luca.ferrari@sidequest.test | Luca Ferrari | luca.ferrari | ADMIN | `SideQuest!2026` |

### Missioni demo

Il seeder crea sei missioni a Napoli, se il database non ne contiene ancora, e cinque fuori Napoli se mancano. I luoghi sono simulati: non serve spostarsi.

| Missione | Autore | Modalità | Risposte automatiche |
|---|---|---|---|
| I murales dei Quartieri Spagnoli | giulia.esposito | Ordinaria | `azzurro` |
| L'enigma di Castel dell'Ovo | marco.russo | Ordinaria | `virgilio`, `marinari` |
| Tramonto segreto sul lungomare | giulia.esposito | Segreta, 20 min | `comunale` |
| Tre tappe nel centro storico | marco.russo | Segreta, 45 min | `chiara`, `immacolata` |
| Sfida creativa: un haiku sulla città | marco.russo | Ordinaria | – (solo approvazione) |
| Bozza: caccia al tesoro al Vomero | giulia.esposito | Ordinaria, in bozza | – |
| Una giornata nel Foro di Pompei (≈ 22 km) | marco.russo | Ordinaria | `vesuvio` |
| La cascata segreta della Reggia, Caserta (≈ 25 km) | giulia.esposito | Segreta, 30 min | `diana` |
| Il buco della serratura dell'Aventino, Roma | anna.romano | Ordinaria | `san pietro` |
| Il Porcellino del Mercato Nuovo, Firenze | anna.romano | Ordinaria | `naso` |
| L'enigma della Galleria, Milano | anna.romano | Ordinaria | `toro` |

Le ultime cinque servono a provare "Vicino a me": da Napoli Pompei entra con il raggio di 25 km e Caserta con 50 km, mentre Roma, Firenze e Milano compaiono solo scegliendo un punto vicino a loro sulla mappa.

Le missioni risultano già svolte da altri utenti, con tutti gli esiti (create se il database non ha ancora partecipazioni, negli ultimi giorni):

| Partecipante | Missione | Esito |
|---|---|---|
| anna.romano | L'enigma di Castel dell'Ovo | Completata, 40 punti |
| marco.russo | I murales dei Quartieri Spagnoli | Completata, 50 punti (foto approvata da Giulia) |
| giulia.esposito | Sfida creativa: un haiku sulla città | Completata, 25 punti (approvata da Marco) |
| anna.romano | I murales dei Quartieri Spagnoli | Abbandonata dopo una risposta sbagliata |
| anna.romano | Tramonto segreto sul lungomare | Scaduta: fatto solo l'obiettivo facoltativo |
| giulia.esposito | Tre tappe nel centro storico | Scaduta: seconda tappa sbagliata |
| anna.romano | Sfida creativa: un haiku sulla città | In corso: l'haiku aspetta la revisione di Marco ("Prove da revisionare") |
| giulia.esposito | Una giornata nel Foro di Pompei | In corso: risposta giusta, la foto aspetta la revisione di Marco |

Così, entrando come giulia.esposito, il catalogo mostra tutti i motivi per cui una missione non si può accettare: "Creata da te", "In corso", "Completata" e "Già tentata" (la segreta scaduta). Il filtro "Solo quelle che posso accettare" le nasconde.

Chi ha già partecipato non può modificare la missione: per provare la modifica c'è la bozza di Giulia.


## Test

| Livello | Strumento | Quanti | Cosa copre |
|---|---|---|---|
| Unità | JUnit 5 (test parametrizzati) | 212 | Regole di dominio: timer, punteggio, transizioni di stato, accettazione, verifica delle prove, formato delle immagini |
| Integrazione | Spring Boot Test + MockMvc + Testcontainers (PostgreSQL reale) | 75 | API REST, sicurezza, persistenza, notifiche e stream SSE |
| Frontend | Vitest | 48 | Gestione errori, sessione, pagine di partecipazione, notifiche e utenti, validazioni lato client, geolocalizzazione, utilità |
| End-to-end | Playwright (Chromium) | 20 | Flussi completi nel browser contro lo stack Docker |

### Backend

Serve Docker in esecuzione (Testcontainers avvia PostgreSQL).

```bash
cd backend
./mvnw verify            # test + report di copertura in target/site/jacoco
```

Senza JDK installato si possono eseguire in un container (da Windows/PowerShell, dalla cartella del progetto):

```powershell
docker run --rm -v "${PWD}\backend:/app" -v sidequest-m2:/root/.m2 -v //var/run/docker.sock:/var/run/docker.sock -e TESTCONTAINERS_HOST_OVERRIDE=host.docker.internal -w /app maven:3.9-eclipse-temurin-21 sh ./mvnw -B verify '-Djacoco.execFile=/tmp/jacoco.exec'
```

`-Djacoco.execFile=/tmp/jacoco.exec` tiene il file di copertura fuori dalla cartella montata: su Docker Desktop la sua scrittura byte per byte rallentava la chiusura dei test di 30 secondi.

### Frontend

Anche il front-end si testa in un container, senza Node sull'host. Le dipendenze stanno in un volume Docker e non nella cartella del progetto (da Windows/PowerShell, dalla cartella del progetto):

```powershell
docker run --rm -v "${PWD}\frontend:/app" -v sidequest-frontend-modules:/app/node_modules -w /app node:24-alpine sh -c "npm ci --no-audit --no-fund && npx ng test --watch=false"
```

### End-to-end (Playwright)

I test girano su uno **stack separato** (progetto Compose `sidequest-e2e`, porta 8082) con un database nuovo, cancellato alla fine: il database della demo non viene toccato. Un container con Playwright e Chromium esegue i test contro il frontend.

```powershell
powershell -ExecutionPolicy Bypass -File e2e\run-isolated.ps1     # Windows
```

```bash
sh e2e/run-isolated.sh                                            # Linux / macOS
```

Il report HTML resta in `e2e/playwright-report/`. Ogni test crea i propri utenti (con nomi e cognomi italiani realistici) e le proprie missioni tramite l'API, quindi i test sono indipendenti tra loro.

| # | Scenario | Requisito | Tipo |
|---|---|---|---|
| 1 | Un visitatore anonimo cerca una missione e ne apre il dettaglio | R03 | positivo |
| 2 | Gli obiettivi di una missione segreta non arrivano al browser prima dell'accettazione (pagina e risposta HTTP) | R03, TECWEB 4 | **negativo** |
| 3 | La mappa mostra le missioni georeferenziate con attribuzione OpenStreetMap e popup | R03, TECWEB 5 | positivo |
| 4 | La registrazione segnala i campi non validi, poi apre la sessione con cookie non leggibile da JavaScript | R01 | negativo + positivo |
| 5 | Una pagina protetta porta al login, che rifiuta la password sbagliata e poi riporta alla pagina | R01 | **negativo** |
| 6 | L'autore crea una missione segreta dall'editor (bloccato senza risposta attesa) e la pubblica | R02 | positivo |
| 7 | Risposta automatica sbagliata, poi corretta, poi chiusura con punteggio | R04, R05 | positivo |
| 8 | Il conto alla rovescia di una missione segreta non riparte ricaricando la pagina | R04 | **negativo** |
| 9 | Il partecipante abbandona la missione | R05 | positivo |
| 10 | Foto inviata dal partecipante, approvata dall'autore; il partecipante vede l'esito senza ricaricare | R05, R06 | positivo |
| 11 | L'autore riceve in tempo reale la notifica di accettazione | R06, TECWEB 6 | positivo |
| 12 | Un utente normale non entra nell'area admin (interfaccia e API) e un anonimo non crea missioni | R01 | **autorizzativo** |
| 13 | Un utente non vede la partecipazione di un altro e non accetta la propria missione | R04 | **autorizzativo** |
| 14 | L'admin archivia la missione di un altro utente dalla sua pagina; un utente normale non vede il pulsante e l'API gli risponde 403 | R01, R02 | **autorizzativo** |
| 15 | Un account disabilitato dall'admin perde subito la sessione | R01 | **autorizzativo** |
| 16 | Su schermo da 375 px menu, elenco e mappa funzionano senza scorrimento orizzontale | TECWEB 1 | positivo |
| 17 | Un utente compone e pubblica un percorso dall'editor; chi lo segue sblocca la seconda tappa completando la prima; senza login non si compone | R19 | positivo + **autorizzativo** |
| 18 | Con la geolocalizzazione concessa le missioni vicine sono ordinate per distanza e filtrate per raggio | R20 | positivo |
| 19 | Con il permesso di geolocalizzazione negato si sceglie il punto con un clic sulla mappa | R20 | **negativo** |
| 20 | La documentazione delle API (Swagger UI) si apre nel browser con gli endpoint | TECWEB 2 | positivo |

## Sviluppo locale (alternativa a Docker)

Richiede JDK 21 e Node 24 installati sull'host. Il database resta in Docker:

```bash
docker compose up -d postgres
cd backend && ./mvnw spring-boot:run -Dspring-boot.run.profiles=demo
cd frontend && npm ci && npm start    # http://localhost:4200, /api inoltrato a :8080
```

Per lanciare il backend fuori da Compose, esponi la porta 5432 di postgres o imposta `DB_URL`.

## Documentazione

| Documento | Contenuto |
|---|---|
| [docs/SCHEDA.md](docs/SCHEDA.md) | Scheda sintetica: gruppo, componenti, tecnologie, API principali |
| [docs/ASSUNZIONI.md](docs/ASSUNZIONI.md) | Decisioni di progetto, assunzioni e rischi residui |
| [docs/api/openapi.json](docs/api/openapi.json) | Specifica OpenAPI 3 esportata (la versione viva è su `/api/swagger-ui.html`) |
| [docs/qualita/SONARQUBE.md](docs/qualita/SONARQUBE.md) | Report SonarQube del back-end con l'analisi delle criticità |

## Struttura

```
backend/    Spring Boot 3.5 (Java 21), Flyway, Spring Security
frontend/   Angular 22 (standalone components), Leaflet
e2e/        test end-to-end Playwright
docs/       traccia, scheda, assunzioni, OpenAPI, report di qualità
```

## Tecnologie

Java 21, Spring Boot 3.5, Spring Data JPA, Spring Security, Flyway, springdoc-openapi, PostgreSQL 17, Angular 22, Leaflet, nginx, Docker Compose, JUnit 5, Testcontainers, JaCoCo, Vitest, Playwright.

## Qualità

```bash
docker compose --profile quality up -d sonarqube   # http://localhost:9000
cd backend && ./mvnw verify sonar:sonar -Dsonar.host.url=http://localhost:9000 -Dsonar.token=<token>
```

Ultima analisi: quality gate superato, 0 bug, 0 vulnerabilità, 0 code smell, copertura 91 % (dettagli in [docs/qualita/SONARQUBE.md](docs/qualita/SONARQUBE.md)).
