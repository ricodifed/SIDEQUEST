# SideQuest

Applicazione web per creare, scoprire e completare piccole missioni sul territorio.
Progetto integrato di Tecnologie Web e Ingegneria del Software, Università di Napoli Federico II, a.a. 2026/27.

> Stato: **Fase 3 di 11**. Sono pronti l'infrastruttura, il modello di dominio con lo schema del database e R01 (account, accesso, profilo, amministrazione utenti). R02–R06 arrivano nelle fasi successive.

## Funzionalità realizzate

- **R01 – Account, accesso, profilo**
  - Registrazione, login e logout. La sessione è un JWT in un cookie `HttpOnly`, `SameSite=Strict`: il token non è leggibile da JavaScript.
  - Profilo personale: nickname, nome, cognome, presentazione, cambio password.
  - Area amministrativa (solo ADMIN): ricerca utenti, cambio ruolo (USER, MODERATOR, ADMIN), disabilitazione degli account. Ruolo e abilitazione valgono subito, anche per le sessioni già aperte.
  - Errori delle API in formato Problem Details (RFC 7807), con un codice stabile e gli errori per campo.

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

| Email | Ruolo | Password |
|---|---|---|
| user@sidequest.test | USER | `SideQuest!2026` |
| user2@sidequest.test | USER | `SideQuest!2026` |
| moderator@sidequest.test | MODERATOR | `SideQuest!2026` |
| admin@sidequest.test | ADMIN | `SideQuest!2026` |

## Test

Backend: unit test e test d'integrazione con PostgreSQL in Testcontainers (serve Docker in esecuzione).

```bash
cd backend
./mvnw verify
```

Frontend:

```bash
cd frontend
npm ci
npx ng test --watch=false
```

## Sviluppo locale

```bash
docker compose up -d postgres
cd backend && ./mvnw spring-boot:run -Dspring-boot.run.profiles=demo
cd frontend && npm start        # http://localhost:4200, /api inoltrato a :8080
```

Per lanciare il backend fuori da Compose, esponi la porta 5432 di postgres o imposta `DB_URL`.

## Struttura

```
backend/    Spring Boot 3.5 (Java 21), Flyway, Spring Security
frontend/   Angular 22 (standalone components), Leaflet
docs/       traccia, assunzioni (docs/ASSUNZIONI.md)
e2e/        test Playwright (fase 10)
```

## Tecnologie

Java 21, Spring Boot 3.5, Spring Data JPA, Spring Security, Flyway, springdoc-openapi, PostgreSQL 17, Angular 22, Leaflet, nginx, Docker Compose, JUnit 5, Testcontainers.

## Qualità (opzionale)

```bash
docker compose --profile quality up -d sonarqube   # http://localhost:9000
```
