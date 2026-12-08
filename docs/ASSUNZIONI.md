# Assunzioni e decisioni di progetto

Ogni voce riporta la decisione e il motivo. Il file si aggiorna a ogni fase.

## Dominio

| # | Decisione | Motivazione |
|---|-----------|-------------|
| D1 | "Autore" non e' un ruolo ma la relazione utente -> missione creata. Ruoli: USER, MODERATOR, ADMIN. | Chiunque puo' creare missioni; i ruoli servono solo per i permessi di gestione. |
| D2 | Un autore non puo' accettare la propria missione. | Evita punteggi ottenuti senza sfida. |
| D3 | Un utente non puo' avere due partecipazioni attive alla stessa missione. | Rende univoco il timer e lo stato dei progressi. |
| D4 | Obiettivi con verifica `AUTO` (risposta testuale confrontata dal server) o `REVIEW` (l'autore approva o rifiuta la prova). | Copre sia enigmi con risposta certa sia prove creative non verificabili automaticamente. |
| D5 | Il confronto `AUTO` e' testuale: si ignorano maiuscole/minuscole e spazi iniziali e finali, nient'altro (niente sinonimi o somiglianza). | Regola semplice, prevedibile e testabile; varianti diverse vanno previste dall'autore. |
| D6 | Punteggio = somma dei punti degli obiettivi verificati. La missione e' COMPLETATA solo se tutti gli obiettivi obbligatori sono verificati entro la scadenza. ABBANDONATA e SCADUTA non danno punti. | Criterio coerente e verificabile richiesto da R05. |
| D7 | Luoghi e prove possono essere simulati: nessun controllo GPS. | Ammesso dalla traccia (nota in A.1). |
| D8 | Missioni ordinarie senza timer; missioni segrete con durata in minuti obbligatoria, da 1 a 1440 (24 ore). | Il timer ha senso solo dove gli obiettivi sono nascosti; un giorno basta per missioni "brevi" come quelle della traccia. |
| D9 | Si puo' accettare di nuovo una missione solo se nessun tentativo precedente e' attivo o completato; per le missioni segrete non e' ammesso un secondo tentativo in nessun caso. | Chi ha gia' visto gli obiettivi segreti non deve poter ripartire avvantaggiato; una missione completata non deve dare punti due volte. |
| D10 | "Nessun partecipante ha iniziato" = nessuno ha mai accettato la missione. Dopo la prima accettazione il contenuto e' bloccato; resta possibile archiviarla. | Chi accetta deve trovare le regole che ha accettato; l'accettazione e' l'evento osservabile e non ambiguo. |
| D11 | Ciclo di vita della missione: DRAFT -> PUBLISHED -> ARCHIVED (anche DRAFT -> ARCHIVED). Si accettano solo missioni PUBLISHED. | Pubblicazione esplicita richiesta da R02; l'archiviazione toglie la missione dal catalogo senza cancellare lo storico. |
| D12 | Una missione ha da 1 a 20 obiettivi, almeno uno obbligatorio; ogni obiettivo vale da 0 a 1000 punti. | Senza un obiettivo obbligatorio il completamento non avrebbe senso; i limiti evitano abusi. |
| D13 | Una prova REJECTED si puo' reinviare finche' la partecipazione accetta prove; una prova in revisione no; un obiettivo VERIFIED e' definitivo. | Consente di correggere un errore senza sommergere l'autore di invii doppi. |
| D14 | Completamento: automatico quando tutti gli obiettivi (anche facoltativi) sono verificati; oppure il partecipante chiude quando tutti gli obbligatori sono verificati. | Il partecipante sceglie se puntare ai facoltativi o chiudere subito. |
| D15 | Scadenza: allo scoccare esatto della scadenza non si accettano piu' prove. Se a quel punto gli obbligatori sono tutti verificati la missione e' COMPLETATA; se uno o piu' obbligatori hanno una prova ancora in revisione la partecipazione passa in AWAITING_REVIEW e l'esito dipende dalla decisione dell'autore; altrimenti e' SCADUTA. | La prova conta se inviata in tempo: il ritardo dell'autore nel revisionare non deve penalizzare il partecipante. |
| D16 | Il vincolo D3 e' garantito anche dal database con un indice unico parziale sulle partecipazioni attive. | Due richieste di accettazione simultanee non possono creare due partecipazioni attive. |

## Sicurezza e architettura

| # | Decisione | Motivazione |
|---|-----------|-------------|
| S1 | Sessione stateless con JWT firmato (HMAC) e scadenza, consegnato in un cookie `HttpOnly`, `SameSite=Strict`, `Secure` nel profilo `prod`. Non si usa `localStorage`. | Il token non e' leggibile da JavaScript: un eventuale XSS non puo' rubarlo. |
| S2 | Front-end e API sulla stessa origine: `proxy.conf.json` con `ng serve`, nginx che inoltra `/api` in Docker Compose. | Il cookie `SameSite=Strict` viene inviato solo a richieste same-site; niente CORS da configurare. |
| S3 | Logout = il server sovrascrive il cookie con uno scaduto. | Con `HttpOnly` il client non puo' cancellarlo da solo. |
| S4 | Notifiche live con `EventSource` nativo: il cookie viene inviato in automatico, quindi non serve l'header `Authorization`. | API standard del browser, nessuna libreria in piu'. |
| S5 | Utenti non autenticati ricevono 401, utenti autenticati senza permesso ricevono 403. | Semantica HTTP corretta, il front-end distingue "fai login" da "non puoi". |
| S6 | Password con BCrypt. | Hash lento e con sale, standard di Spring Security. |

### Rischi residui (S1-S4)

- **CSRF**: con l'autenticazione via cookie il browser allega il cookie da solo. La protezione e' `SameSite=Strict`, supportato da tutti i browser moderni; non c'e' un token CSRF dedicato. Un browser molto vecchio che ignora `SameSite` resterebbe esposto.
- **Revoca**: il JWT e' stateless, quindi un token gia' emesso resta valido fino alla scadenza anche dopo il logout (che toglie il cookie solo da quel browser). La durata e' limitata (default 120 minuti).
- **XSS**: il cookie `HttpOnly` impedisce di leggere il token, ma uno script iniettato potrebbe comunque fare richieste a nome dell'utente finche' la pagina e' aperta. Angular applica l'escaping dei template per default.
- **HTTP in locale**: in Compose il cookie non e' `Secure` perche' l'app gira su `http://localhost`. In produzione si attiva il profilo `prod` dietro HTTPS.

## Dati demo

| # | Decisione | Motivazione |
|---|-----------|-------------|
| X1 | Gli account demo li crea un seeder Java attivo solo con il profilo Spring `demo`, con password BCrypt. Nessuna migrazione Flyway con dati demo. | Le migrazioni restano solo schema; in produzione basta non attivare `demo`. Il seeder e' idempotente. |
| X2 | La password degli account demo e' una credenziale di test pubblica, documentata nel README. | Serve ai valutatori per la demo; non protegge dati reali. |
