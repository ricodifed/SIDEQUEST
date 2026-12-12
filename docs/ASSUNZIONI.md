# Assunzioni e decisioni di progetto

Ogni voce riporta la decisione e il motivo. Il file si aggiorna a ogni fase.

## Dominio

| # | Decisione | Motivazione |
|---|-----------|-------------|
| D1 | "Autore" non e' un ruolo ma la relazione utente -> missione creata. Ruoli: USER e ADMIN. | Chiunque puo' creare missioni; i ruoli servono solo per i permessi di gestione. La traccia chiede funzioni di "amministrazione o moderazione" (A.1) e funzioni amministrative (R01), che ha ADMIN; la moderazione dei contenuti e' il pacchetto C, non assegnato. Il ruolo MODERATOR, che non aveva permessi propri, e' stato tolto. |
| D2 | Un autore non puo' accettare la propria missione. | Evita punteggi ottenuti senza sfida. |
| D3 | Un utente non puo' avere due partecipazioni attive alla stessa missione. | Rende univoco il timer e lo stato dei progressi. |
| D4 | Obiettivi con verifica `AUTO` (risposta testuale confrontata dal server) o `REVIEW` (l'autore approva o rifiuta la prova). | Copre sia enigmi con risposta certa sia prove creative non verificabili automaticamente. |
| D5 | Il confronto `AUTO` e' testuale: si ignorano maiuscole/minuscole e spazi iniziali e finali, nient'altro (niente sinonimi o somiglianza). | Regola semplice, prevedibile e testabile; varianti diverse vanno previste dall'autore. |
| D6 | Punteggio = somma dei punti degli obiettivi verificati. La missione e' COMPLETATA solo se tutti gli obiettivi obbligatori sono verificati entro la scadenza. ABBANDONATA e SCADUTA non danno punti. | Criterio coerente e verificabile richiesto da R05. |
| D7 | Luoghi e prove possono essere simulati: nessun controllo GPS. | Ammesso dalla traccia (nota in A.1). |
| D8 | Missioni ordinarie senza timer; missioni segrete con durata in minuti obbligatoria, da 1 a 1440 (24 ore). | Il timer ha senso solo dove gli obiettivi sono nascosti; un giorno basta per missioni "brevi" come quelle della traccia. |
| D9 | Si puo' accettare di nuovo una missione solo se nessun tentativo precedente e' attivo o completato; per le missioni segrete non e' ammesso un secondo tentativo in nessun caso. | Chi ha gia' visto gli obiettivi segreti non deve poter ripartire avvantaggiato; una missione completata non deve dare punti due volte. |
| D10 | "Nessun partecipante ha iniziato" = nessuno ha mai accettato la missione. Dopo la prima accettazione il contenuto e' bloccato; resta possibile archiviarla. Modifica e accettazione bloccano la riga della missione: se arrivano insieme, la seconda aspetta la prima. | Chi accetta deve trovare le regole che ha accettato; l'accettazione e' l'evento osservabile e non ambiguo. |
| D11 | Ciclo di vita della missione: DRAFT -> PUBLISHED -> ARCHIVED (anche DRAFT -> ARCHIVED). Si accettano solo missioni PUBLISHED. | Pubblicazione esplicita richiesta da R02; l'archiviazione toglie la missione dal catalogo senza cancellare lo storico. |
| D12 | Una missione ha da 1 a 20 obiettivi, almeno uno obbligatorio; ogni obiettivo vale da 0 a 1000 punti. | Senza un obiettivo obbligatorio il completamento non avrebbe senso; i limiti evitano abusi. |
| D13 | Una prova REJECTED si puo' reinviare finche' la partecipazione accetta prove; una prova in revisione no; un obiettivo VERIFIED e' definitivo. | Consente di correggere un errore senza sommergere l'autore di invii doppi. |
| D14 | Completamento: automatico quando tutti gli obiettivi (anche facoltativi) sono verificati; oppure il partecipante chiude quando tutti gli obbligatori sono verificati. | Il partecipante sceglie se puntare ai facoltativi o chiudere subito. |
| D15 | Scadenza: allo scoccare esatto della scadenza non si accettano piu' prove. Se a quel punto gli obbligatori sono tutti verificati la missione e' COMPLETATA; se uno o piu' obbligatori hanno una prova ancora in revisione la partecipazione passa in AWAITING_REVIEW e l'esito dipende dalla decisione dell'autore; altrimenti e' SCADUTA. | La prova conta se inviata in tempo: il ritardo dell'autore nel revisionare non deve penalizzare il partecipante. |
| D17 | L'autore gestisce contenuto, pubblicazione e archiviazione delle proprie missioni. Un ADMIN puo' archiviare qualsiasi missione (funzione amministrativa di R01), ma non modificarne il contenuto ne' vederne le risposte attese. | Chi gestisce la piattaforma deve poter togliere una missione dal catalogo senza riscriverla. |
| D18 | Le missioni in bozza e la vista completa con le risposte attese (`/api/missions/{id}/manage`) sono visibili solo all'autore. | Le risposte AUTO non devono mai arrivare ad altri utenti. |
| D19 | Il catalogo pubblico mostra solo missioni PUBLISHED. Bozze e archiviate rispondono 404 anche se si conosce l'id. | Una bozza non e' pronta, un'archiviata e' stata ritirata. |
| D20 | "Stato di disponibilita'" (R03) e' calcolato per chi guarda: disponibile, creata da te, in corso, completata, gia' tentata. Il filtro "solo quelle che posso accettare" usa le stesse regole dell'accettazione (D2, D3, D9). Per gli anonimi tutte le missioni pubblicate sono disponibili (dopo l'accesso). | Il catalogo non deve promettere un'accettazione che il server poi rifiuterebbe. |
| D21 | La ricerca per parola chiave cerca in titolo, presentazione e nome del luogo, senza distinzione di maiuscole; `%` e `_` sono cercati alla lettera. | Comportamento prevedibile e nessuna wildcard SQL controllata dall'utente. |
| D22 | Prima dell'accettazione una missione segreta espone solo presentazione, categoria, durata, luogo, numero di obiettivi e punteggio massimo. Gli obiettivi non sono in nessun DTO pubblico; quelli delle ordinarie sono visibili ma mai con la risposta attesa. | Requisito R03 e vincolo TECWEB sul timer: il client non riceve gli obiettivi prima del momento consentito. |
| D23 | Timer: `accettata_il` e `scadenza = accettata_il + durata` si fissano all'accettazione con il Clock del server e la colonna `deadline` non e' aggiornabile. Nessun endpoint riceve istanti o durate dal client. Il tempo residuo e' sempre calcolato dal server e restituito con `serverNow`. | Ricarica, cambio dispositivo e orologio locale manomesso non possono allungare il tempo (R04). |
| D24 | La scadenza si riconosce in due modi: a ogni lettura della partecipazione (che salva il nuovo stato) e con un job schedulato ogni 30 secondi (`DEADLINE_CHECK_MS`) per le partecipazioni che nessuno apre. | La lettura garantisce che l'utente non veda mai uno stato superato; il job chiude anche quelle abbandonate nel browser. |
| D25 | L'orologio del server ha risoluzione al millisecondo. | PostgreSQL salva i microsecondi: con i nanosecondi di Java l'istante restituito all'accettazione e quello riletto dal database differirebbero. |
| D26 | Il conto alla rovescia nel browser parte dai secondi residui del server e misura il tempo trascorso con `performance.now()`, un orologio monotono che non cambia se si sposta l'ora del dispositivo. La pagina si risincronizza con il server ogni 30 secondi e allo zero. | E' solo una visualizzazione: l'esito lo decide comunque il server. |
| D27 | La partecipazione e' visibile al partecipante e all'autore della missione (che dovra' revisionare le prove); solo il partecipante puo' abbandonarla. | Ownership verificata nel service. |
| D28 | Prova = testo (max 1000 caratteri) e/o un'immagine PNG, JPEG o WebP fino a 5 MB. Per gli obiettivi AUTO serve il testo, che e' la risposta. | Prove simulate ammesse dalla traccia; i limiti proteggono spazio e banda. |
| D29 | Il formato dell'immagine si riconosce dai primi byte del file e deve coincidere con il Content-Type dichiarato; il nome del file lo genera il server (UUID). Le immagini stanno sul volume `uploads`, fuori dalla cartella pubblica, e si leggono solo da `/api/participations/{id}/objectives/{o}/image` (partecipante e autore) con `X-Content-Type-Options: nosniff`. | Evita file travestiti da immagine, path traversal e accesso diretto alle prove di altri. |
| D30 | Reinviando una prova rifiutata, l'immagine precedente viene cancellata; se l'invio fallisce, la nuova immagine non resta sul disco. | Nessun file orfano. |
| D31 | Ogni operazione su una partecipazione applica prima l'eventuale scadenza in una transazione separata, che blocca la riga: se piu' richieste arrivano insieme allo scadere del tempo, la prima chiude e le altre leggono l'esito. Anche prove, revisioni, conclusione e abbandono bloccano la riga: due revisioni simultanee si eseguono una dopo l'altra e l'ultima conclude la missione. | Lo stato SCADUTA resta salvato anche quando la richiesta (per esempio una prova in ritardo) viene rifiutata. |
| D32 | L'autore vede in "Revisioni" tutte le prove in attesa delle proprie missioni e le approva o rifiuta con una nota facoltativa. | Verifica REVIEW di D4. |
| D33 | Eventi che generano notifiche: accettazione (all'autore), prova da revisionare (all'autore), prova approvata o rifiutata (al partecipante), missione completata (a partecipante e autore), scaduta o in attesa di revisione (al partecipante), abbandonata (all'autore), missione archiviata (ai partecipanti attivi). L'esito delle risposte automatiche e' immediato nella pagina e non genera una notifica. | Copre gli eventi chiesti da R06 senza notificare l'utente delle azioni che ha appena fatto lui stesso. |
| D34 | Le notifiche nascono da eventi di dominio registrati dagli aggregati (`ParticipationEvent`, `MissionEvent`) e ascoltati dal modulo notifiche dopo il commit. | I moduli del nucleo non conoscono le notifiche; pacchetti futuri (classifiche, badge) potranno ascoltare gli stessi eventi. Se l'operazione fallisce, nessuna notifica parte. |
| D35 | Ogni notifica viene prima salvata e poi inviata via SSE alle connessioni aperte del destinatario (piu' schede o dispositivi). Il client usa l'`EventSource` nativo; a ogni (ri)connessione ricarica il conteggio delle non lette. Un commento SSE ogni 25 secondi tiene viva la connessione, e la connessione scade dopo 30 minuti (il browser si riconnette da solo). | Notifiche senza refresh (R06) che restano consultabili; nessuna notifica persa durante una disconnessione. |
| D36 | Una notifica e' visibile e modificabile solo dal destinatario; per gli altri risponde 404. | Non rivela l'esistenza di notifiche altrui. |
| D37 | Categorie: Esplorazione, Enigma, Cultura, Fotografia e Creativa sono i tipi di missione citati dalla traccia (A.1); Sport e Altro sono aggiunti per le missioni che non rientrano nei primi cinque. | La traccia elenca esempi, non un elenco chiuso; "Altro" evita di forzare una missione in una categoria sbagliata. |
| D16 | Il vincolo D3 e' garantito anche dal database con un indice unico parziale sulle partecipazioni attive. | Due richieste di accettazione simultanee non possono creare due partecipazioni attive. |

## Sicurezza e architettura

| # | Decisione | Motivazione |
|---|-----------|-------------|
| S1 | Sessione stateless con JWT firmato (HMAC) e scadenza, consegnato in un cookie `HttpOnly`, `SameSite=Strict`, `Secure` nel profilo `prod`. Non si usa `localStorage`. | Il token non e' leggibile da JavaScript: un eventuale XSS non puo' rubarlo. |
| S2 | Front-end e API sulla stessa origine: `proxy.conf.json` con `ng serve`, nginx che inoltra `/api` in Docker Compose. | Il cookie `SameSite=Strict` viene inviato solo a richieste same-site; niente CORS da configurare. |
| S3 | Logout = il server sovrascrive il cookie con uno scaduto. | Con `HttpOnly` il client non puo' cancellarlo da solo. |
| S4 | Notifiche live con `EventSource` nativo: il cookie viene inviato in automatico, quindi non serve l'header `Authorization`. | API standard del browser, nessuna libreria in piu'. |
| S5 | Utenti non autenticati ricevono 401, utenti autenticati senza permesso ricevono 403. | Semantica HTTP corretta, il front-end distingue "fai login" da "non puoi". |
| S6 | Password con BCrypt; regole: 8-72 caratteri con almeno una lettera e una cifra (72 e' il limite di BCrypt, che conta i byte: con molte lettere accentate il massimo e' piu' basso). | Hash lento e con sale, standard di Spring Security. |
| S7 | Il JWT contiene solo l'id utente. A ogni richiesta l'utente si rilegge dal database: ruolo e abilitazione valgono subito, e un account disabilitato perde la sessione alla richiesta successiva. | Riduce il problema della revoca dei token stateless al costo di una lettura per richiesta. |
| S8 | Un cookie con token scaduto, manomesso o di un utente disabilitato viene cancellato e la richiesta prosegue come anonima: le API pubbliche rispondono normalmente, quelle protette con 401. | Un cookie vecchio non deve bloccare l'esplorazione pubblica (R03). |
| S9 | Il login risponde allo stesso modo (401 `BAD_CREDENTIALS`) per email inesistente e password sbagliata, e confronta comunque un hash BCrypt per non rivelare dal tempo di risposta quali email esistono. Un account disabilitato riceve 403 solo dopo una password corretta. | Evita l'enumerazione degli account. |
| S10 | Ogni nuovo account ha ruolo USER; i ruoli li cambia un ADMIN. Un admin non puo' cambiare ruolo o disabilitare se stesso. | Impedisce di restare senza amministratori per errore. |
| S11 | Dati personali modificabili (R01): nickname, nome, cognome e presentazione. Il nickname e' unico senza distinzione tra maiuscole e minuscole: il client verifica la disponibilita' mentre si scrive (`GET /api/auth/nickname-availability`), il service la ricontrolla al salvataggio e un indice unico su `lower(nickname)` (schema iniziale, `V1__create_schema.sql`) la garantisce anche con richieste simultanee. L'email identifica l'account e non si modifica; il cambio password non e' previsto (non richiesto dalla traccia). | Nome e cognome restano modificabili perche' R01 chiede "informazioni personali modificabili". |
| S12 | Il controllo dei ruoli e' doppio: per prefisso di URL nella configurazione di Spring Security e di nuovo nei service. Le guardie Angular servono solo all'interfaccia. | Un service richiamato da un nuovo endpoint resta protetto. |
| S13 | Il `returnUrl` del login accetta solo percorsi interni che iniziano con una sola `/`. | Evita redirect verso siti esterni (open redirect). |
| S14 | nginx invia una Content Security Policy (script solo dallo stesso sito, immagini esterne solo dai tile di OpenStreetMap, chiamate di rete solo verso la stessa origine, niente iframe) e le intestazioni `X-Content-Type-Options`, `X-Frame-Options`, `Referrer-Policy`, `Permissions-Policy`. Il CSS critico inline di Angular e' disattivato perche' richiederebbe uno script inline. | Riduce l'impatto di un eventuale XSS e il clickjacking. Gli stili inline restano ammessi perche' li usano Angular e Leaflet. |
| S15 | Ogni errore delle API e' un Problem Details con stato corretto: anche gli errori generati da Spring prima dei controller (Content-Type non supportato, parametri non validi) rispondono 4xx e non 500. Gli errori interni non espongono dettagli. | Il front-end puo' sempre mostrare un messaggio comprensibile. |

### Rischi residui (S1-S4)

- **CSRF**: con l'autenticazione via cookie il browser allega il cookie da solo. La protezione e' `SameSite=Strict`, supportato da tutti i browser moderni; non c'e' un token CSRF dedicato. Un browser molto vecchio che ignora `SameSite` resterebbe esposto.
- **Revoca**: il JWT e' stateless, quindi un token gia' emesso resta valido fino alla scadenza anche dopo il logout (che toglie il cookie solo da quel browser). La durata e' limitata (default 120 minuti) e la disabilitazione dell'account lo invalida subito (S7).
- **XSS**: il cookie `HttpOnly` impedisce di leggere il token, ma uno script iniettato potrebbe comunque fare richieste a nome dell'utente finche' la pagina e' aperta. Angular applica l'escaping dei template per default.
- **Stream SSE dopo la disabilitazione**: un account disabilitato non apre nuove connessioni, ma uno stream gia' aperto resta attivo fino alla sua scadenza (max 30 minuti).
- **Forza bruta sul login**: non c'e' limitazione del numero di tentativi. BCrypt rallenta ogni tentativo ma non lo blocca.
- **HTTP in locale**: in Compose il cookie non e' `Secure` perche' l'app gira su `http://localhost`. In produzione si attiva il profilo `prod` dietro HTTPS.

## Architettura

| # | Decisione | Motivazione |
|---|-----------|-------------|
| A1 | Package per funzionalita' (`auth`, `user`, `mission`, `participation`, `notification`, `explore`, `common`, piu' `demo` per il seeder), divisi al loro interno in `api`, `domain`, `service`, `repository` secondo necessita'. Il pacchetto E sta in un package a parte, `exploration`. | Ogni requisito ha un posto preciso; il pacchetto opzionale si aggiunge come nuovo package senza modificare il nucleo. |
| A2 | Le dipendenze tra package vanno in un solo verso: `participation` dipende da `mission`, non il contrario. Quando `mission` deve sapere se ci sono partecipanti usa l'interfaccia `MissionUsage`, implementata in `participation`. | Inversione delle dipendenze: niente cicli tra package, moduli sostituibili e testabili. |

## Interfaccia

| # | Decisione | Motivazione |
|---|-----------|-------------|
| U1 | Layout responsive con breakpoint a 640 px (menu a tendina) e 860 px (Esplora: elenco e mappa alternati); controlli toccabili di almeno 44 px. | Tutti i flussi usabili su mobile (requisito TECWEB 1). |
| U2 | Banner quando il browser e' offline (`navigator.onLine` ed eventi `online`/`offline`); gli errori di rete delle richieste mostrano "Impossibile contattare il server". | Gestione degli errori di rete visibile all'utente. |
| U3 | Errori JavaScript imprevisti: messaggio generico all'utente e dettaglio in console. Se dopo un aggiornamento la scheda chiede file non piu' esistenti, la pagina si ricarica da sola (al massimo una volta al minuto). | Nessuna interfaccia bloccata senza spiegazioni. |
| U5 | Identita' visiva: blu notte e terracotta, motivo a linee topografiche, missioni segrete su superficie scura, cronometro come elemento distintivo; tipografia sans-serif (Manrope) e JetBrains Mono per le cifre, font self-hosted per rispettare la CSP; badge a pillola e pulsanti piatti. | Riconoscibile ma moderna; nessuna risorsa esterna. |
| U6 | Le azioni che non si possono annullare (accettare una missione segreta, abbandonare, archiviare) chiedono conferma in una finestra dell'app, non con `window.confirm()`. | Stesso stile su desktop e mobile; alcuni browser integrati in altre applicazioni chiudono da soli la finestra del browser rispondendo "Annulla", rendendo l'azione impossibile. |
| U4 | Indirizzi inesistenti mostrano una pagina "non trovata" invece di reindirizzare in silenzio. | L'utente capisce che il link e' sbagliato. |

## Pacchetto E – Esplorazione avanzata (R19, R20)

Codice nel package `exploration` (back-end) e in `features/exploration` (front-end). Il nucleo non dipende dal pacchetto: i percorsi hanno tabelle proprie (`paths`, `path_steps`, nello schema iniziale), le rotte del pacchetto sono in un file a parte e gli endpoint pubblici del pacchetto si registrano tramite l'interfaccia `PublicEndpoints`.

| # | Decisione | Motivazione |
|---|-----------|-------------|
| E1 | Un percorso ha da 2 a 10 missioni distinte, tutte pubblicate al momento della composizione e della pubblicazione. Chiunque abbia l'accesso puo' comporre un percorso anche con missioni create da altri. | "Sequenza di missioni pubblicate" (R19); i limiti evitano percorsi banali o infiniti. |
| E2 | Ciclo di vita DRAFT -> PUBLISHED -> ARCHIVED. Si modifica solo in bozza: dopo la pubblicazione l'ordine delle tappe non cambia. L'autore archivia i propri percorsi, un admin qualsiasi. Le bozze sono visibili solo all'autore. | Chi sta seguendo un percorso non deve vedersi cambiare le tappe sotto i piedi. |
| E3 | Il progresso non si salva: si calcola dalle partecipazioni dell'utente alle missioni delle tappe. Una tappa e' completata se l'utente ha completato quella missione, anche prima di aprire il percorso o al di fuori di esso. | Una sola fonte di verita' (gli esiti delle missioni); niente stato duplicato da tenere allineato. |
| E4 | Condizione di sblocco (default della traccia): una tappa non iniziata e' disponibile se e' la prima o se la precedente e' completata con successo; altrimenti e' bloccata. Il blocco vale nell'interfaccia del percorso: la missione resta comunque accettabile dal catalogo, perche' il nucleo non conosce i percorsi. | Rispetta l'indipendenza del nucleo dai pacchetti; un percorso e' una guida, non un vincolo sulle missioni. |
| E5 | Missione ritirata (archiviata): se l'utente l'aveva gia' completata la tappa resta completata; altrimenti diventa "ritirata", viene saltata e non entra nel conteggio: la tappa successiva si sblocca in base all'ultima tappa svolgibile che la precede. Lo stesso vale per una tappa con una missione creata dall'utente stesso, che non puo' accettarla. | Un percorso non deve restare bloccato per sempre per cause che l'utente non controlla. |
| E6 | Missione scaduta o abbandonata: per le missioni ordinarie si puo' riprovare, quindi la tappa torna "non iniziata". Per una segreta gia' tentata senza successo (non si riprova, D9) la tappa diventa "non completabile" e il percorso risulta bloccato. | Coerente con le regole di accettazione del nucleo. |
| E7 | Missioni vicine: `GET /api/missions/nearby?lat&lng&radiusKm`, raggio di default 5 km (da 0,1 a 50), al massimo 50 risultati. Il database prefiltra con un rettangolo di lat/lng; distanza esatta (Haversine, raggio terrestre 6371,0088 km) e ordinamento li calcola il server. Le segrete compaiono con la sola presentazione. | Ordinamento affidabile e indipendente dal client; il prefiltro evita di calcolare la distanza di tutte le missioni. |
| E8 | La posizione del dispositivo si chiede solo quando l'utente preme "Usa la mia posizione". Se il permesso e' negato, la posizione non arriva in tempo o la API non esiste, un messaggio lo spiega e il punto si sceglie con un clic sulla mappa (sempre disponibile). La Geolocation API richiede un contesto sicuro: HTTPS oppure `localhost`. | Consenso esplicito e alternativa manuale richiesti da R20. |

## Dati demo

| # | Decisione | Motivazione |
|---|-----------|-------------|
| X1 | Gli account demo li crea un seeder Java attivo solo con il profilo Spring `demo`, con password BCrypt. Nessuna migrazione Flyway con dati demo. | Le migrazioni restano solo schema; in produzione basta non attivare `demo`. Il seeder e' idempotente. |
| X3 | Gli account demo hanno nomi e cognomi realistici (Giulia Esposito, Marco Russo, Anna Romano, Luca Ferrari) e nickname `nome.cognome`. I test E2E generano anch'essi persone e titoli realistici e girano su uno stack Docker separato con un database usa e getta. | La demo all'esame mostra dati credibili e non viene mai sporcata dai dati dei test. |
| X2 | La password degli account demo e' una credenziale di test pubblica, documentata nel README. | Serve ai valutatori per la demo; non protegge dati reali. |
