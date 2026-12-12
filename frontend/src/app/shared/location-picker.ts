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
import { DEFAULT_CENTER, clickedPoint, osmTileLayer } from './osm';

/**
 * Mappa per scegliere il luogo (opzionale) di una missione: un clic posiziona il punto.
 * Chi non usa la mappa puo' indicare il luogo a parole nel campo "Nome del luogo" del form.
 */
@Component({
  selector: 'app-location-picker',
  template: `
    <div class="map-frame"><div #map class="map" role="application" aria-label="Mappa: fai clic per scegliere il luogo"></div></div>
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
    .map { height: 280px; }
    .actions { display: flex; justify-content: space-between; align-items: center; gap: 0.5rem; margin-top: 0.5rem; flex-wrap: wrap; }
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
        this.changed.emit(clickedPoint(e.latlng));
      }
    });
    this.showMarker(start);
  }

  /** Inquadra da vicino un luogo trovato per indirizzo. */
  focus(value: GeoLocation): void {
    this.map?.setView([value.latitude, value.longitude], 16);
  }

  private showMarker(value: GeoLocation | null): void {
    if (!this.map) {
      return;
    }
    this.marker?.remove();
    this.marker = undefined;
    if (value) {
      // Un luogo cercato per indirizzo puo' stare fuori dall'area visibile: la mappa ci si sposta.
      const point = L.latLng(value.latitude, value.longitude);
      if (!this.map.getBounds().contains(point)) this.map.setView(point, 16);
      this.marker = L.circleMarker(point, {
        radius: 10,
        color: '#1b2a41',
        weight: 3,
        fillColor: '#b13f1a',
        fillOpacity: 0.9,
      }).addTo(this.map);
    }
  }

  ngOnDestroy(): void {
    this.map?.remove();
  }
}
