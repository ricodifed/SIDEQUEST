package it.unina.sidequest.exploration.domain;

import it.unina.sidequest.exploration.domain.GeoDistance.BoundingBox;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.within;

/**
 * haversineKm(lat1, lng1, lat2, lng2). Classi di equivalenza: stesso punto, punti vicini,
 * lontani, antipodi, attraversamento dell'antimeridiano, poli; valori limite delle coordinate
 * (+-90, +-180 validi; appena fuori non validi).
 */
class GeoDistanceTest {

    @ParameterizedTest(name = "({0},{1}) -> ({2},{3}) = {4} km")
    @CsvSource({
            "40.8518, 14.2681, 40.8518, 14.2681, 0,     0.001",   // stesso punto
            "40.8518, 14.2681, 41.9028, 12.4964, 188.4, 0.1",     // Napoli - Roma
            "0,       0,       1,       0,       111.2, 0.1",     // un grado di latitudine
            "0,       179.5,   0,       -179.5,  111.2, 0.1",     // attraversa l'antimeridiano
            "90,      0,       -90,     0,       20015.1, 1",     // da polo a polo (limiti di latitudine)
            "0,       -180,    0,       0,       20015.1, 1",     // antipodi (limite di longitudine)
            "40.8518, 14.2681, 40.8608, 14.2681, 1.0,   0.01"     // circa 1 km verso nord
    })
    void distanceMatchesKnownValues(double lat1, double lng1, double lat2, double lng2, double km, double tolerance) {
        assertThat(GeoDistance.haversineKm(lat1, lng1, lat2, lng2)).isCloseTo(km, within(tolerance));
        // La distanza e' simmetrica.
        assertThat(GeoDistance.haversineKm(lat2, lng2, lat1, lng1)).isCloseTo(km, within(tolerance));
    }

    @ParameterizedTest(name = "({0},{1}) non valido")
    @CsvSource({"90.0001, 0", "-90.0001, 0", "0, 180.0001", "0, -180.0001", "NaN, 0", "0, NaN"})
    void coordinatesOutsideWgs84AreRejected(double lat, double lng) {
        assertThatIllegalArgumentException().isThrownBy(() -> GeoDistance.haversineKm(lat, lng, 0, 0));
        assertThatIllegalArgumentException().isThrownBy(() -> GeoDistance.haversineKm(0, 0, lat, lng));
    }

    @Test
    void boundingBoxContainsEveryPointWithinTheRadius() {
        BoundingBox box = GeoDistance.boundingBox(40.85, 14.27, 5);
        // Punti a 5 km esatti nelle quattro direzioni cardinali.
        double dLat = Math.toDegrees(5 / GeoDistance.EARTH_RADIUS_KM);
        assertThat(box.minLat()).isLessThanOrEqualTo(40.85 - dLat + 1e-9);
        assertThat(box.maxLat()).isGreaterThanOrEqualTo(40.85 + dLat - 1e-9);
        assertThat(GeoDistance.haversineKm(40.85, 14.27, 40.85, box.maxLng())).isCloseTo(5, within(0.01));
        assertThat(GeoDistance.haversineKm(40.85, 14.27, 40.85, box.minLng())).isCloseTo(5, within(0.01));
    }

    @Test
    void boundingBoxWidensLongitudeNearPolesAndAntimeridian() {
        assertThat(GeoDistance.boundingBox(89.99, 0, 10)).extracting(BoundingBox::minLng, BoundingBox::maxLng)
                .containsExactly(-180.0, 180.0);
        assertThat(GeoDistance.boundingBox(0, 179.99, 10)).extracting(BoundingBox::minLng, BoundingBox::maxLng)
                .containsExactly(-180.0, 180.0);
        assertThatIllegalArgumentException().isThrownBy(() -> GeoDistance.boundingBox(0, 0, 0));
    }
}
