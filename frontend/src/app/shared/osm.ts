import * as L from 'leaflet';

/** Centro di default delle mappe: Napoli. */
export const DEFAULT_CENTER: L.LatLngTuple = [40.8518, 14.2681];

/**
 * Tile di OpenStreetMap con l'attribuzione richiesta dalla licenza ODbL e dalla
 * tile usage policy (https://operations.osmfoundation.org/policies/tiles/).
 */
export function osmTileLayer(): L.TileLayer {
  return L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
    maxZoom: 19,
    attribution: '&copy; <a href="https://www.openstreetmap.org/copyright" target="_blank" rel="noopener">OpenStreetMap</a> contributors',
  });
}
