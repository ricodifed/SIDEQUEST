# SideQuest – Scheda sintetica

| | |
|---|---|
| **Identificativo del gruppo** | 2627_024 |
| **Componenti** | 1 – lavoro individuale *(nome, cognome, matricola ed email istituzionale da completare)* |
| **Tipologia** | Progetto integrato (Tecnologie Web + Ingegneria del Software), consegna ordinaria |
| **Requisiti** | Nucleo comune R01–R06 + pacchetto E limitato ai primi due requisiti: R19 (percorsi di missioni) e R20 (missioni vicine). R21 non previsto. |
| **Pacchetti assegnati** | E (ultima cifra dell'ID 4 → 4 mod 5 = 4 → E); per un gruppo individuale con consegna ordinaria si richiedono solo i primi due requisiti del pacchetto |
| **File di consegna** | `TW_2627_024.zip` (Tecnologie Web), `SWE_2627_024.pdf` e `SWE_2627_024.zip` (Ingegneria del Software) |
| **Repository** | Monorepo: `backend/`, `frontend/`, `e2e/`, `docs/` |
| **Avvio** | `docker compose up --build` → <http://localhost:8081> (account demo nel README) |

## Componenti e tecnologie

| Componente | Tecnologie | Responsabilità |
|---|---|---|
| Front-end (SPA) | Angular 22 (standalone, signals), Leaflet + OpenStreetMap, servito da nginx | Interfaccia responsive, mappa, conto alla rovescia, notifiche live con `EventSource` |
| Back-end | Java 21, Spring Boot 3.5 (Web, Data JPA, Security, Validation), Flyway, springdoc-openapi | API REST, regole di dominio, timer autorevole, verifica delle prove, notifiche SSE |
| Database | PostgreSQL 17 | Persistenza di account, missioni, partecipazioni, progressi, notifiche |
| Infrastruttura | Docker Compose (postgres, backend, frontend; profili `e2e` e `quality`) | Avvio riproducibile in un comando |
| Qualità e test | JUnit 5, Testcontainers, JaCoCo, Vitest, Playwright, SonarQube | 277 test back-end, 40 front-end, 19 end-to-end; report SonarQube |

**Sicurezza**: sessione JWT in cookie `HttpOnly`, `SameSite=Strict`, con scadenza; password BCrypt; ruoli USER / ADMIN controllati nella configurazione di sicurezza e di nuovo nei service; CSP e intestazioni di sicurezza da nginx; nessun segreto nel repository (`.env.example`).

## API principali

Documentazione completa: Swagger UI su `/api/swagger-ui.html`, specifica in `docs/api/openapi.json`. Errori in formato Problem Details (RFC 7807).

| Area | Endpoint | Accesso |
|---|---|---|
| Sessione | `POST /api/auth/register`, `POST /api/auth/login`, `POST /api/auth/logout`, `GET /api/auth/session`, `GET /api/auth/nickname-availability` | pubblico |
| Profilo | `GET/PUT /api/users/me` | autenticato |
| Amministrazione | `GET /api/admin/users`, `PATCH /api/admin/users/{id}/role`, `PATCH /api/admin/users/{id}/enabled` | ADMIN |
| Catalogo (R03) | `GET /api/missions`, `GET /api/missions/map`, `GET /api/missions/{id}` | pubblico (gli obiettivi delle missioni segrete non sono mai inclusi) |
| Autore (R02) | `POST /api/missions`, `PUT /api/missions/{id}`, `POST /api/missions/{id}/publish`, `POST /api/missions/{id}/archive`, `GET /api/missions/{id}/manage`, `GET /api/me/missions` | autore (archiviazione anche ADMIN) |
| Luoghi (R02) | `GET /api/places/search?q` (indirizzo → coordinate, tramite Nominatim di OpenStreetMap) | autenticato |
| Partecipazione (R04) | `POST /api/missions/{id}/participations`, `GET /api/participations/{id}`, `POST /api/participations/{id}/abandon`, `GET /api/me/participations` | partecipante (lettura anche autore) |
| Partecipanti di una missione | `GET /api/missions/{id}/participations` (stato e punteggio di ciascuno) | autore |
| Prove (R05) | `POST /api/participations/{id}/objectives/{o}/proof` (multipart), `POST .../review`, `POST /api/participations/{id}/complete`, `GET .../image`, `GET /api/me/reviews` | partecipante / autore |
| Percorsi (R19) | `GET /api/paths`, `GET /api/paths/{id}` (con progresso di chi guarda), `POST /api/paths`, `PUT /api/paths/{id}`, `POST /api/paths/{id}/publish`, `POST /api/paths/{id}/archive`, `GET /api/me/paths` | lettura pubblica, composizione autenticata |
| Missioni vicine (R20) | `GET /api/missions/nearby?lat&lng&radiusKm` | pubblico |
| Notifiche (R06) | `GET /api/notifications/stream` (SSE), `GET /api/notifications`, `GET /api/notifications/unread-count`, `POST /api/notifications/{id}/read`, `POST /api/notifications/read-all` | destinatario |

## Punti chiave

- **Timer delle missioni segrete**: la scadenza (`accettata_il + durata`) la fissa il server all'accettazione e non è più modificabile. Il tempo residuo lo calcola sempre il server, che chiude le partecipazioni scadute a ogni lettura e con un job ogni 30 secondi.
- **Obiettivi segreti**: nessun DTO pubblico li contiene; si leggono solo dalla partecipazione, dopo l'accettazione.
- **Notifiche**: nascono da eventi di dominio, vengono salvate e inviate via SSE dopo il commit, e restano consultabili via REST.
- **Pacchetto E**: package `exploration`, senza dipendenze del nucleo verso di esso. Il progresso dei percorsi si calcola dagli esiti delle missioni; la distanza delle missioni vicine la calcola il server con Haversine.
- **Decisioni e assunzioni**: `docs/ASSUNZIONI.md`. Qualità: `docs/qualita/SONARQUBE.md`.
