import {
  Component,
  ElementRef,
  OnDestroy,
  afterNextRender,
  effect,
  inject,
  input,
  viewChild,
} from '@angular/core';
import { Router } from '@angular/router';
import * as L from 'leaflet';
import { MapPoint } from '../core/explore-models';
import { CATEGORY_LABELS, MODE_LABELS } from '../core/mission-models';
import { DEFAULT_CENTER, osmTileLayer } from './osm';

/**
 * Mappa interattiva delle missioni georeferenziate (R03). I popup si costruiscono con
 * nodi DOM e textContent, mai con HTML concatenato: i titoli sono scritti dagli utenti.
 */
@Component({
  selector: 'app-missions-map',
  template: `<div #map class="map" role="region" aria-label="Mappa delle missioni" data-testid="missions-map"></div>`,
  styles: `
    :host { display: block; }
    .map { height: 100%; min-height: 320px; border-radius: 10px; border: 1px solid var(--sq-border); }
  `,
})
export class MissionsMap implements OnDestroy {
  readonly points = input<MapPoint[]>([]);

  private readonly router = inject(Router);
  private readonly mapElement = viewChild.required<ElementRef<HTMLDivElement>>('map');
  private map?: L.Map;
  private readonly layer = L.featureGroup();

  constructor() {
    afterNextRender(() => {
      this.map = L.map(this.mapElement().nativeElement).setView(DEFAULT_CENTER, 12);
      osmTileLayer().addTo(this.map);
      this.layer.addTo(this.map);
      this.render(this.points());
    });
    effect(() => this.render(this.points()));
  }

  private render(points: MapPoint[]): void {
    if (!this.map) {
      return;
    }
    this.layer.clearLayers();
    for (const p of points) {
      L.circleMarker([p.latitude, p.longitude], {
        radius: 10,
        color: '#fff',
        weight: 2,
        fillColor: p.mode === 'TIMED_SECRET' ? '#3b2a6b' : '#127a70',
        fillOpacity: 0.9,
      })
        .bindPopup(() => this.popup(p))
        .addTo(this.layer);
    }
    if (points.length > 0) {
      this.map.fitBounds(this.layer.getBounds(), { padding: [30, 30], maxZoom: 15 });
    }
  }

  private popup(p: MapPoint): HTMLElement {
    const box = document.createElement('div');
    const title = document.createElement('strong');
    title.textContent = p.title;
    const meta = document.createElement('div');
    meta.textContent = `${CATEGORY_LABELS[p.category]} · ${MODE_LABELS[p.mode]}`;
    const open = document.createElement('a');
    open.href = `/missions/${p.id}`;
    open.textContent = 'Apri la missione';
    open.addEventListener('click', (event) => {
      event.preventDefault();
      void this.router.navigate(['/missions', p.id]);
    });
    box.append(title, meta, open);
    return box;
  }

  /** Va chiamato quando il contenitore cambia dimensione (per esempio cambio vista su mobile). */
  invalidateSize(): void {
    this.map?.invalidateSize();
  }

  ngOnDestroy(): void {
    this.map?.remove();
  }
}
