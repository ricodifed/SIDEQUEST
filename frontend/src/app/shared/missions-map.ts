import {
  Component,
  ElementRef,
  OnDestroy,
  afterNextRender,
  effect,
  inject,
  input,
  output,
  viewChild,
} from '@angular/core';
import { Router } from '@angular/router';
import * as L from 'leaflet';
import { MapPoint } from '../core/explore-models';
import { CATEGORY_LABELS, GeoLocation, MODE_LABELS } from '../core/mission-models';
import { DEFAULT_CENTER, clickedPoint, osmTileLayer } from './osm';

/**
 * Mappa interattiva delle missioni georeferenziate (R03). I popup si costruiscono con
 * nodi DOM e textContent, mai con HTML concatenato: i titoli sono scritti dagli utenti.
 *
 * Opzionalmente (R20) mostra un punto di riferimento con il cerchio del raggio di ricerca e,
 * con {@code pickable}, emette il punto cliccato (alternativa manuale alla geolocalizzazione).
 */
@Component({
  selector: 'app-missions-map',
  host: { class: 'map-frame' },
  template: `<div #map class="map" role="region" aria-label="Mappa delle missioni" data-testid="missions-map"></div>`,
  styles: `
    :host { display: flex; flex-direction: column; min-height: 260px; }
    .map { flex: 1; min-height: 0; }
  `,
})
export class MissionsMap implements OnDestroy {
  readonly points = input<MapPoint[]>([]);
  readonly center = input<GeoLocation | null>(null);
  readonly radiusKm = input<number | null>(null);
  readonly pickable = input(false);
  readonly picked = output<GeoLocation>();

  private readonly router = inject(Router);
  private readonly mapElement = viewChild.required<ElementRef<HTMLDivElement>>('map');
  private map?: L.Map;
  private readonly layer = L.featureGroup();
  private resize?: ResizeObserver;
  /** Area da inquadrare appena la mappa diventa visibile: da nascosta misura 0 e lo zoom verrebbe sbagliato. */
  private pendingFit: [L.LatLngBounds, L.FitBoundsOptions] | null = null;

  constructor() {
    afterNextRender(() => {
      this.map = L.map(this.mapElement().nativeElement).setView(DEFAULT_CENTER, 12);
      osmTileLayer().addTo(this.map);
      this.layer.addTo(this.map);
      this.map.on('click', (e: L.LeafletMouseEvent) => {
        if (this.pickable()) {
          this.picked.emit(clickedPoint(e.latlng));
        }
      });
      this.render(this.points());
      this.resize = new ResizeObserver(() => {
        if (this.isHidden()) return;
        this.map?.invalidateSize();
        if (this.pendingFit) this.fit(...this.pendingFit);
      });
      this.resize.observe(this.mapElement().nativeElement);
    });
    effect(() => this.render(this.points(), this.center(), this.radiusKm()));
  }

  private render(points: MapPoint[], center: GeoLocation | null = this.center(),
                 radiusKm: number | null = this.radiusKm()): void {
    if (!this.map) {
      return;
    }
    this.layer.clearLayers();
    let area: L.Circle | null = null;
    if (center) {
      if (radiusKm) {
        area = L.circle([center.latitude, center.longitude], {
          radius: radiusKm * 1000, color: '#c4421b', weight: 1.5, fillOpacity: 0.06, interactive: false,
        }).addTo(this.layer);
      }
      L.circleMarker([center.latitude, center.longitude], {
        radius: 7, color: '#fff', weight: 3, fillColor: '#c4421b', fillOpacity: 1, interactive: false,
      }).addTo(this.layer);
    }
    for (const p of points) {
      L.circleMarker([p.latitude, p.longitude], {
        radius: p.mode === 'TIMED_SECRET' ? 11 : 10,
        color: '#fbf7ee',
        weight: 3,
        fillColor: p.mode === 'TIMED_SECRET' ? '#1b2a41' : '#2a6a5d',
        fillOpacity: 0.95,
        dashArray: p.mode === 'TIMED_SECRET' ? '4 3' : undefined,
      })
        .bindPopup(() => this.popup(p))
        .addTo(this.layer);
    }
    if (area) {
      this.fit(area.getBounds(), { padding: [20, 20] });
    } else if (points.length > 0 || center) {
      this.fit(this.layer.getBounds(), { padding: [30, 30], maxZoom: 15 });
    }
  }

  private fit(bounds: L.LatLngBounds, options: L.FitBoundsOptions): void {
    this.pendingFit = this.isHidden() ? [bounds, options] : null;
    if (!this.pendingFit) this.map?.fitBounds(bounds, options);
  }

  private isHidden(): boolean {
    return this.mapElement().nativeElement.offsetWidth === 0;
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

  ngOnDestroy(): void {
    this.resize?.disconnect();
    this.map?.remove();
  }
}
