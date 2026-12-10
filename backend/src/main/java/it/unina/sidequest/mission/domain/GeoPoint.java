package it.unina.sidequest.mission.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** Coordinate WGS84 di una missione. Il luogo e' opzionale e puo' essere simulato. */
@Embeddable
public class GeoPoint {

    @Column(name = "latitude")
    private double latitude;

    @Column(name = "longitude")
    private double longitude;

    protected GeoPoint() {
    }

    public GeoPoint(double latitude, double longitude) {
        requireValid(latitude, longitude);
        this.latitude = latitude;
        this.longitude = longitude;
    }

    /** @throws IllegalArgumentException se una coordinata e' fuori dall'intervallo WGS84 */
    public static void requireValid(double latitude, double longitude) {
        if (Double.isNaN(latitude) || latitude < -90 || latitude > 90) {
            throw new IllegalArgumentException("latitude must be between -90 and 90");
        }
        if (Double.isNaN(longitude) || longitude < -180 || longitude > 180) {
            throw new IllegalArgumentException("longitude must be between -180 and 180");
        }
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }
}
