import { DestroyRef, ErrorHandler, Injectable, inject, signal } from '@angular/core';

/**
 * Stato globale dell'interfaccia: connessione di rete (API navigator.onLine ed eventi
 * online/offline del browser) ed eventuale errore imprevisto da mostrare all'utente.
 */
@Injectable({ providedIn: 'root' })
export class AppStatus {
  readonly online = signal(typeof navigator === 'undefined' ? true : navigator.onLine);
  readonly unexpectedError = signal(false);

  constructor() {
    if (typeof window === 'undefined') return;
    const update = () => this.online.set(navigator.onLine);
    window.addEventListener('online', update);
    window.addEventListener('offline', update);
    inject(DestroyRef).onDestroy(() => {
      window.removeEventListener('online', update);
      window.removeEventListener('offline', update);
    });
  }
}

/**
 * Errori JavaScript non gestiti: si registrano in console e si avvisa l'utente con un
 * messaggio generico, invece di lasciare l'interfaccia in uno stato incoerente senza spiegazioni.
 */
@Injectable()
export class AppErrorHandler implements ErrorHandler {
  private readonly status = inject(AppStatus);

  handleError(error: unknown): void {
    console.error(error);
    if (isStaleChunkError(error) && reloadOnce()) {
      return;
    }
    this.status.unexpectedError.set(true);
  }
}

/**
 * Dopo un aggiornamento dell'app, una scheda rimasta aperta puo' chiedere file JavaScript
 * che non esistono piu' (i nomi contengono un hash). In quel caso si ricarica la pagina.
 */
export function isStaleChunkError(error: unknown): boolean {
  const message = error instanceof Error ? error.message : String(error);
  return /Failed to fetch dynamically imported module|Loading chunk .* failed|Importing a module script failed/i.test(message);
}

/** Ricarica al massimo una volta per minuto, per non entrare in un ciclo se il server e' giu'. */
function reloadOnce(): boolean {
  const key = 'sq-chunk-reload-at';
  const last = Number(sessionStorage.getItem(key) ?? 0);
  if (Date.now() - last < 60_000) {
    return false;
  }
  sessionStorage.setItem(key, String(Date.now()));
  location.reload();
  return true;
}
