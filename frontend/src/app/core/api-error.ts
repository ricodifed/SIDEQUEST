import { HttpErrorResponse } from '@angular/common/http';
import { Problem } from './models';

/** Errore pronto per la UI: messaggio leggibile, codice stabile ed errori per campo. */
export interface ApiError {
  status: number;
  code: string;
  message: string;
  fieldErrors: Record<string, string>;
}

/** Converte qualsiasi errore HTTP o di rete in un {@link ApiError}. */
export function toApiError(error: unknown): ApiError {
  if (error instanceof HttpErrorResponse) {
    if (error.status === 0) {
      return {
        status: 0,
        code: 'NETWORK_ERROR',
        message: 'Impossibile contattare il server. Controlla la connessione e riprova.',
        fieldErrors: {},
      };
    }
    const body = (typeof error.error === 'object' && error.error ? error.error : {}) as Partial<Problem>;
    return {
      status: error.status,
      code: body.code ?? `HTTP_${error.status}`,
      message: body.detail ?? defaultMessage(error.status),
      fieldErrors: body.errors ?? {},
    };
  }
  return { status: -1, code: 'UNKNOWN', message: 'Si e\' verificato un errore imprevisto.', fieldErrors: {} };
}

function defaultMessage(status: number): string {
  if (status === 401) return 'Devi accedere per continuare.';
  if (status === 403) return 'Non hai i permessi per questa operazione.';
  if (status === 404) return 'Elemento non trovato.';
  if (status >= 500) return 'Il server ha avuto un problema. Riprova tra poco.';
  return 'Richiesta non valida.';
}
