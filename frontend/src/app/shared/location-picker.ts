import {
  Component,
  ElementRef,
  OnDestroy,
  afterNextRender,
  effect,
  input,
  output,
  viewChild,
} from '@angular/core';
import * as L from 'leaflet';
import { GeoLocation } from '../core/mission-models';
import { DEFAULT_CENTER, osmTileLayer } from './osm';

/**
 * Mappa per scegliere il luogo (opzionale) di una missione: un clic posiziona il punto.
 * Le coordinate si possono anche scrivere a mano nei campi del form, per chi non usa la mappa.
 */
@Component({
  selector: 'app-location-picker',
  template: `
    <div #map class="map" role="application" aria-label="Mappa: fai clic per scegliere il luogo"></div>
    <div class="actions">
      <span class="muted">
        @if (value(); as v) {
          {{ v.latitude.toFixed(5) }}, {{ v.longitude.toFixed(5) }}
        } @else {
          Nessun luogo: fai clic sulla mappa per sceglierlo.
        }
      </span>
      @if (value() && !disabled()) {
        <button type="button" class="btn small" (click)="changed.emit(null)">Rimuovi luogo</button>
      }
    </div>
  `,
  styles: `
    .map { height: 280px; border-radius: 8px; border: 1px solid var(--sq-border); }
    .actions { display: flex; justify-content: space-between; align-items: center; gap: 0.5rem; margin-top: 0.4rem; flex-wrap: wrap; }
  `,
})
export class LocationPicker implements OnDestroy {
  readonly value = input<GeoLocation | null>(null);
  readonly disabled = input(false);
  readonly changed = output<GeoLocation | null>();

  private readonly mapElement = viewChild.required<ElementRef<HTMLDivElement>>('map');
  private map?: L.Map;
  private marker?: L.CircleMarker;

  constructor() {
    afterNextRender(() => this.initMap());
    effect(() => this.showMarker(this.value()));
  }

  private initMap(): void {
    const start = this.value();
    this.map = L.map(this.mapElement().nativeElement).setView(
      start ? [start.latitude, start.longitude] : DEFAULT_CENTER,
      start ? 15 : 12,
    );
    osmTileLayer().addTo(this.map);
    this.map.on('click', (e: L.LeafletMouseEvent) => {
      if (!this.disabled()) {
        this.changed.emit({
          latitude: Number(e.latlng.lat.toFixed(6)),
          longitude: Number(e.latlng.lng.toFixed(6)),
        });
      }
    });
    this.showMarker(start);
  }

  private showMarker(value: GeoLocation | null): void {
    if (!this.map) {
      return;
    }
    this.marker?.remove();
    this.marker = undefined;
    if (value) {
      this.marker = L.circleMarker([value.latitude, value.longitude], {
        radius: 9,
        color: '#3b2a6b',
        fillColor: '#127a70',
        fillOpacity: 0.85,
      }).addTo(this.map);
    }
  }

  ngOnDestroy(): void {
    this.map?.remove();
  }
}
