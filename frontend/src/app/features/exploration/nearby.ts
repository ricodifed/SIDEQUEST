import { HttpClient, HttpParams } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { toApiError } from '../../core/api-error';
import { count } from '../../core/count';
import { AVAILABILITY_LABELS, MapPoint, toMapPoints } from '../../core/explore-models';
import { DEFAULT_RADIUS_KM, NearbyResult, RADIUS_OPTIONS } from '../../core/exploration-models';
import { CATEGORY_LABELS, GeoLocation } from '../../core/mission-models';
import { SessionService } from '../../core/session.service';
import { MissionsMap } from '../../shared/missions-map';

type Source = 'device' | 'map';

/** Messaggio per ogni esito negativo della Geolocation API, sempre con l'alternativa manuale. */
export function geolocationErrorMessage(code: number | 'unsupported'): string {
  const fallback = ' Fai clic sulla mappa per scegliere un punto.';
  switch (code) {
    case 'unsupported':
      return 'Il browser non supporta la geolocalizzazione.' + fallback;
    case 1:
      return 'Permesso di localizzazione negato: puoi consentirlo dalle impostazioni del sito nel browser.' + fallback;
    case 3:
      return 'La posizione non e\' arrivata in tempo.' + fallback;
    default:
      return 'Posizione non disponibile.' + fallback;
  }
}

/**
 * Missioni vicine (R20). La posizione si chiede solo quando l'utente preme il pulsante; la
 * distanza e l'ordinamento li calcola il server (Haversine). Se il permesso e' negato o la
 * geolocalizzazione non e' disponibile, si sceglie il punto con un clic sulla mappa.
 */
@Component({
  selector: 'app-nearby',
  imports: [FormsModule, RouterLink, MissionsMap],
  template: `
    <h1>Missioni vicino a me</h1>
    <p class="muted">Usa la posizione del dispositivo oppure fai clic sulla mappa per scegliere un punto.</p>

    <section class="card controls" aria-label="Posizione e raggio">
      <button type="button" class="btn primary" (click)="locate()" [disabled]="locating()" data-testid="nearby-locate">
        {{ locating() ? 'Ricerca della posizione...' : 'Usa la mia posizione' }}
      </button>
      <label class="inline-field">
        <span>Raggio</span>
        <select [ngModel]="radius()" (ngModelChange)="setRadius($event)" name="radius" data-testid="nearby-radius">
          @for (r of radiusOptions; track r) { <option [ngValue]="r">{{ r }} km</option> }
        </select>
      </label>
      <p class="status" [class.alert]="!!geoError()" [class.info]="!!geoError()" role="status" aria-live="polite"
         data-testid="nearby-status">{{ status() }}</p>
    </section>

    @if (error()) { <p class="alert error" role="alert">{{ error() }}</p> }

    <div class="layout">
      <section aria-label="Missioni trovate">
        @if (result(); as r) {
          <p class="muted small">{{ count(r.items.length, 'missione', 'missioni') }} entro {{ r.radiusKm }} km</p>
          <ul class="results" data-testid="nearby-results">
            @for (item of r.items; track item.mission.id) {
              <li class="card result">
                <span class="distance" data-testid="nearby-distance">{{ formatKm(item.distanceKm) }}</span>
                <div class="info">
                  <a [routerLink]="['/missions', item.mission.id]"><strong>{{ item.mission.title }}</strong></a>
                  <span class="muted small">
                    {{ categoryLabels[item.mission.category] }}
                    @if (item.mission.mode === 'TIMED_SECRET') { &middot; segreta, {{ item.mission.durationMinutes }} min }
                    @if (session.isAuthenticated() && item.mission.availability !== 'AVAILABLE') {
                      &middot; {{ availabilityLabels[item.mission.availability] }}
                    }
                  </span>
                </div>
              </li>
            } @empty {
              <li class="card empty">Nessuna missione in questo raggio. Prova ad allargarlo.</li>
            }
          </ul>
        } @else {
          <p class="card muted">Scegli un punto per vedere le missioni piu' vicine.</p>
        }
      </section>
      <app-missions-map class="nearby-map" [points]="points()" [center]="center()" [radiusKm]="radius()"
                        [pickable]="true" (picked)="pick($event)" />
    </div>
  `,
  styles: `
    .controls { display: flex; flex-wrap: wrap; align-items: center; gap: 0.75rem 1.25rem; margin-bottom: 1rem; }
    .inline-field { display: flex; align-items: center; gap: 0.5rem; font-weight: 600; }
    .inline-field select { width: auto; }
    .status { margin: 0; flex-basis: 100%; color: var(--sq-muted); }
    .status.alert { color: var(--sq-ink); }
    .layout { display: grid; gap: 1rem; grid-template-columns: minmax(0, 1fr) minmax(0, 1.2fr); align-items: start; }
    .nearby-map { height: 460px; position: sticky; top: 5rem; }
    .results { list-style: none; padding: 0; margin: 0; display: grid; gap: 0.6rem; }
    .result { display: flex; gap: 0.9rem; align-items: center; padding: 0.75rem 1rem; }
    .distance { font: 700 1rem var(--sq-font-mono); color: var(--sq-terra); min-width: 4.5rem; }
    .info { display: flex; flex-direction: column; min-width: 0; overflow-wrap: anywhere; }
    @media (max-width: 860px) {
      .layout { grid-template-columns: minmax(0, 1fr); }
      .nearby-map { height: 320px; position: static; order: -1; }
    }
  `,
})
export class Nearby {
  private readonly http = inject(HttpClient);
  protected readonly session = inject(SessionService);

  protected readonly count = count;
  protected readonly radiusOptions = RADIUS_OPTIONS;
  protected readonly categoryLabels = CATEGORY_LABELS;
  protected readonly availabilityLabels = AVAILABILITY_LABELS;

  protected readonly center = signal<GeoLocation | null>(null);
  protected readonly source = signal<Source | null>(null);
  protected readonly radius = signal(DEFAULT_RADIUS_KM);
  protected readonly result = signal<NearbyResult | null>(null);
  protected readonly locating = signal(false);
  protected readonly geoError = signal<string | null>(null);
  protected readonly error = signal<string | null>(null);

  /** Se punto o raggio cambiano mentre una ricerca e' in corso, la risposta vecchia si scarta. */
  private lastRequest = 0;
  /** Se mentre si attende la posizione si sceglie un punto sulla mappa, vale il punto scelto. */
  private lastLocate = 0;

  protected readonly status = computed(() => {
    if (this.geoError()) return this.geoError();
    if (this.source() === 'device') return 'Posizione rilevata dal dispositivo.';
    if (this.source() === 'map') return 'Punto scelto sulla mappa.';
    return 'Nessuna posizione scelta.';
  });

  protected readonly points = computed<MapPoint[]>(() => (this.result()?.items ?? []).flatMap((i) => toMapPoints(i.mission)));

  /** Chiede la posizione al browser solo su azione esplicita dell'utente. */
  protected locate(): void {
    this.geoError.set(null);
    if (typeof navigator === 'undefined' || !('geolocation' in navigator)) {
      this.geoError.set(geolocationErrorMessage('unsupported'));
      return;
    }
    const attempt = ++this.lastLocate;
    this.locating.set(true);
    navigator.geolocation.getCurrentPosition(
      (position) => {
        if (attempt !== this.lastLocate) return;
        this.locating.set(false);
        this.setCenter({ latitude: position.coords.latitude, longitude: position.coords.longitude }, 'device');
      },
      (err) => {
        if (attempt !== this.lastLocate) return;
        this.locating.set(false);
        this.geoError.set(geolocationErrorMessage(err.code));
      },
      { enableHighAccuracy: false, timeout: 10_000, maximumAge: 60_000 },
    );
  }

  protected pick(point: GeoLocation): void {
    this.lastLocate++;
    this.locating.set(false);
    this.geoError.set(null);
    this.setCenter(point, 'map');
  }

  protected setRadius(km: number): void {
    this.radius.set(km);
    if (this.center()) void this.search();
  }

  protected formatKm(km: number): string {
    return km < 1 ? `${Math.round(km * 1000)} m` : `${km.toFixed(1).replace('.', ',')} km`;
  }

  private setCenter(point: GeoLocation, source: Source): void {
    this.center.set(point);
    this.source.set(source);
    void this.search();
  }

  private async search(): Promise<void> {
    const c = this.center();
    if (!c) return;
    const request = ++this.lastRequest;
    this.error.set(null);
    const params = new HttpParams().set('lat', c.latitude).set('lng', c.longitude).set('radiusKm', this.radius());
    try {
      const result = await firstValueFrom(this.http.get<NearbyResult>('/api/missions/nearby', { params }));
      if (request === this.lastRequest) this.result.set(result);
    } catch (e) {
      if (request === this.lastRequest) this.error.set(toApiError(e).message);
    }
  }
}
