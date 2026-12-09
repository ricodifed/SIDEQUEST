# Report di qualità del back-end (SonarQube)

Analisi del solo back-end (`backend/`), come richiesto per Ingegneria del Software (C.6, punto 3.g).

- **Strumento**: SonarQube Community Build 26.12 (container `sonarqube:community`, profilo Compose `quality`), profilo di regole predefinito "Sonar way" per Java.
- **Data**: 9 dicembre 2026, dopo il pacchetto E (R19, R20). La prima analisi, precedente al pacchetto E, è descritta più sotto.
- **Copertura**: report JaCoCo generato da `./mvnw verify` (250 test: unità + integrazione con PostgreSQL reale).

## Come riprodurla

```bash
docker compose --profile quality up -d sonarqube          # http://localhost:9000
# creare un token di analisi dall'interfaccia di SonarQube, poi:
cd backend
./mvnw verify sonar:sonar -Dsonar.host.url=http://localhost:9000 -Dsonar.token=<token>
```

## Risultato finale

| Metrica | Valore |
|---|---|
| Quality Gate | **Superato** (anche sul codice nuovo rispetto all'analisi precedente: copertura 89,4 %, duplicazioni 1,8 %, 0 nuovi problemi) |
| Bug | 0 (rating A) |
| Vulnerabilità | 0 (rating A) |
| Security hotspot | 0 (rating A) |
| Code smell | 0 (manutenibilità A) |
| Duplicazioni | 1,0 % (60 righe in 4 blocchi, 2 file) |
| Copertura complessiva | 91,8 % |
| Copertura delle righe | 94,9 % |
| Copertura dei rami | 83,3 % |
| Righe di codice | 4.649 |
| Classi / metodi | 140 / 467 |
| Complessità cognitiva totale | 286 |
| Test | 250 |

## Criticità rilevate dalla prima analisi e come sono state trattate

La prima analisi (nucleo R01–R06, 200 test) ha segnalato 7 problemi (2 blocker, 1 critical, 4 major). Il quality gate era già superato, ma i rating di sicurezza (E) e affidabilità (C) erano bassi.

| # | Regola | Dove | Valutazione | Azione |
|---|---|---|---|---|
| 1 | S6437 – password compromessa (blocker) | `AuthService`: hash fittizio calcolato da una stringa fissa | Problema reale minore: la stringa non proteggeva nulla, ma era un segreto scritto nel codice. Serve solo a rendere uguali i tempi di risposta del login. | L'hash si calcola da un UUID casuale a ogni avvio. |
| 2 | S6437 + S2068 – password nel codice (blocker, major) | `DemoDataSeeder`: password degli account demo | Credenziale di test pubblica, documentata nel README, ma non deve stare nel codice. | Spostata nella proprietà `sidequest.demo.password` (variabile `DEMO_PASSWORD`), usata solo con il profilo `demo`. |
| 3 | S2068 – "PASSWORD" in una costante (2 major) | `UserDtos.PASSWORD_PATTERN` e `PASSWORD_MESSAGE` | **Falso positivo**: sono la regex del formato della password e il relativo messaggio d'errore. | `@SuppressWarnings("java:S2068")` con commento che spiega il motivo. |
| 4 | S4502 – protezione CSRF disattivata (critical) | `SecurityConfig` | **Scelta progettuale documentata** (ASSUNZIONI S1–S4): sessione in cookie HttpOnly `SameSite=Strict` e front-end e API sulla stessa origine, quindi il cookie non viene inviato da richieste partite da altri siti. Rischio residuo: browser molto vecchi che ignorano `SameSite`. | `@SuppressWarnings("java:S4502")` con il rimando alla decisione. Un token CSRF dedicato resta una possibile evoluzione. |
| 5 | S6218 – record con un array (major, bug) | `ProofService.StoredImage(byte[] bytes, ...)` | Problema reale: `equals`/`hashCode` di un record confrontano il riferimento all'array, non il contenuto. | Ridefiniti `equals`, `hashCode` e `toString` sul contenuto dell'array. |

Dopo le correzioni l'analisi riporta 0 problemi aperti. L'analisi successiva al pacchetto E non ha segnalato nuovi problemi.

## Osservazioni

- **Copertura dei rami (83,3 %)**: i rami non coperti sono soprattutto casi difensivi (argomenti nulli, errori di I/O sul disco delle immagini) e alcuni rami dei messaggi di notifica.
- **Complessità**: nessun metodo supera la soglia della regola sulla complessità cognitiva. Le regole di dominio più articolate (`Participation.applyDeadline`, `AcceptancePolicy.check`) sono suddivise in metodi brevi e coperte da test parametrizzati.
- **Duplicazioni (1,0 %)**: riguardano `Mission` e `Path` (pacchetto E), che hanno lo stesso ciclo di vita DRAFT → PUBLISHED → ARCHIVED con metodi `publish`, `archive` e `transitionTo` quasi uguali e campi di audit simili. È una scelta: estrarre una classe base comune avrebbe richiesto di cambiare `Mission`, classe del nucleo già stabile e coperta da test, per un’esigenza del solo pacchetto E. Nel resto del codice non ci sono duplicazioni: i controlli di permesso sono in `ParticipationAccess` e le regole di contenuto in `MissionContent`, ciascuno in un solo punto.
