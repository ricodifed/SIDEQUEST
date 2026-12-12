import { HttpClient } from '@angular/common/http';
import { Component, inject, input, output, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { toApiError } from '../core/api-error';

/** Luogo trovato dal server (GET /api/places/search, dati OpenStreetMap). */
export interface FoundPlace {
  name: string;
  label: string;
  latitude: number;
  longitude: number;
}

/**
 * Cerca l'indirizzo scritto nel campo "Nome del luogo" e lo mette sulla mappa. Si cerca solo quando l'utente lo
 * chiede (pulsante o Invio), mai mentre scrive: lo richiede la policy d'uso di Nominatim.
 */
@Component({
  selector: 'app-place-search',
  template: `
    <div class="place-search">
      <button type="button" class="btn small" (click)="search()" [disabled]="busy() || disabled()" data-testid="place-search">
        {{ busy() ? 'Ricerca...' : 'Cerca sulla mappa' }}
      </button>
      <span class="muted small" role="status" aria-live="polite">{{ message() }}</span>
    </div>
    @if (results().length) {
      <ul class="results" aria-label="Luoghi trovati" data-testid="place-results">
        @for (p of results(); track p.label) {
          <li><button type="button" class="result" (click)="choose(p)">{{ p.label }}</button></li>
        }
      </ul>
    }
  `,
  styles: `
    .place-search { display: flex; align-items: center; gap: 0.6rem; flex-wrap: wrap; }
    .results { list-style: none; padding: 0; margin: 0.5rem 0 0; display: grid; gap: 0.3rem; }
    .result { width: 100%; min-height: 44px; padding: 0.5rem 0.75rem; text-align: left; font: inherit; color: inherit;
      cursor: pointer; background: var(--sq-surface); border: 1px solid var(--sq-line); border-radius: 8px; }
    .result:hover, .result:focus-visible { border-color: var(--sq-terra); background: var(--sq-surface-sunk); }
  `,
})
export class PlaceSearch {
  private readonly http = inject(HttpClient);

  /** Testo da cercare: quello del campo "Nome del luogo". */
  readonly query = input('');
  readonly disabled = input(false);
  readonly picked = output<FoundPlace>();

  protected readonly results = signal<FoundPlace[]>([]);
  protected readonly message = signal('');
  protected readonly busy = signal(false);

  async search(): Promise<void> {
    const q = this.query().trim();
    this.results.set([]);
    if (q.length < 3) {
      this.message.set('Scrivi almeno 3 caratteri, per esempio "Via Toledo, Napoli".');
      return;
    }
    this.busy.set(true);
    this.message.set('');
    try {
      const found = await firstValueFrom(this.http.get<FoundPlace[]>('/api/places/search', { params: { q } }));
      this.results.set(found);
      this.message.set(found.length ? 'Scegli il luogo giusto:' : 'Nessun luogo trovato: prova ad aggiungere la citta\'.');
    } catch (e) {
      this.message.set(toApiError(e).message);
    } finally {
      this.busy.set(false);
    }
  }

  protected choose(place: FoundPlace): void {
    this.results.set([]);
    this.message.set('Luogo messo sulla mappa: puoi spostarlo con un clic.');
    this.picked.emit(place);
  }
}
