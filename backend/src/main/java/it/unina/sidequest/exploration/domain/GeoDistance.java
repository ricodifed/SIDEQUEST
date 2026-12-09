package it.unina.sidequest.exploration.domain;

/**
 * Distanze sulla superficie terrestre (R20). Formula dell'emisenoverso (Haversine) su una
 * sfera di raggio medio: errore sotto lo 0,5 %, piu' che sufficiente per "missioni vicine".
 */
public final class GeoDistance {

    /** Raggio medio della Terra (IUGG), in km. */
    public static final double EARTH_RADIUS_KM = 6371.0088;

    private GeoDistance() {
    }

    /**
     * Distanza in km tra due punti espressi in gradi decimali.
     *
     * @throws IllegalArgumentException se una coordinata e' fuori dall'intervallo WGS84
     */
    public static double haversineKm(double lat1, double lng1, double lat2, double lng2) {
        requireValid(lat1, lng1);
        requireValid(lat2, lng2);
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.pow(Math.sin(dLng / 2), 2);
        return 2 * EARTH_RADIUS_KM * Math.asin(Math.min(1, Math.sqrt(a)));
    }

    /** Rettangolo che contiene il cerchio di raggio dato: serve a prefiltrare nel database. */
    public record BoundingBox(double minLat, double maxLat, double minLng, double maxLng) {
    }

    /**
     * Rettangolo di lat/lng che contiene tutti i punti entro {@code radiusKm}. Vicino ai poli o
     * all'antimeridiano la longitudine si allarga all'intero intervallo (il filtro esatto resta Haversine).
     */
    public static BoundingBox boundingBox(double lat, double lng, double radiusKm) {
        requireValid(lat, lng);
        if (radiusKm <= 0) {
            throw new IllegalArgumentException("radiusKm must be positive");
        }
        double dLat = Math.toDegrees(radiusKm / EARTH_RADIUS_KM);
        double minLat = Math.max(-90, lat - dLat);
        double maxLat = Math.min(90, lat + dLat);
        double cos = Math.cos(Math.toRadians(lat));
        if (maxLat >= 90 || minLat <= -90 || cos < 1e-6) {
            return new BoundingBox(minLat, maxLat, -180, 180);
        }
        double dLng = Math.toDegrees(radiusKm / (EARTH_RADIUS_KM * cos));
        if (dLng >= 180 || lng - dLng < -180 || lng + dLng > 180) {
            return new BoundingBox(minLat, maxLat, -180, 180);
        }
        return new BoundingBox(minLat, maxLat, lng - dLng, lng + dLng);
    }

    private static void requireValid(double lat, double lng) {
        if (Double.isNaN(lat) || lat < -90 || lat > 90) {
            throw new IllegalArgumentException("latitude must be between -90 and 90");
        }
        if (Double.isNaN(lng) || lng < -180 || lng > 180) {
            throw new IllegalArgumentException("longitude must be between -180 and 180");
        }
    }
}
