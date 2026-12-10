import * as L from 'leaflet';
import { GeoLocation } from '../core/mission-models';

/** Centro di default delle mappe: Napoli. */
export const DEFAULT_CENTER: L.LatLngTuple = [40.8518, 14.2681];

/**
 * Punto cliccato, con sei decimali (circa 10 cm). Scorrendo oltre il bordo la mappa si ripete e Leaflet da'
 * longitudini fuori scala: wrap() le riporta tra -180 e 180, come le vuole il server.
 */
export function clickedPoint(latlng: L.LatLng): GeoLocation {
  const { lat, lng } = latlng.wrap();
  return { latitude: Number(lat.toFixed(6)), longitude: Number(lng.toFixed(6)) };
}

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
