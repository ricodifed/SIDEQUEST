import * as L from 'leaflet';
import { clickedPoint } from './osm';

describe('clickedPoint', () => {
  it.each([
    [14.2681234, 14.268123],
    [374.268, 14.268],
    [-345.732, 14.268],
  ])('longitude %s becomes %s', (clicked, expected) => {
    expect(clickedPoint(L.latLng(40.8518, clicked))).toEqual({ latitude: 40.8518, longitude: expected });
  });
});
