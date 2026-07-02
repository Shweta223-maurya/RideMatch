package com.ridematching.common.util;

import java.math.BigDecimal;

public final class GeoUtils {

    private static final double EARTH_RADIUS_KM = 6371.0088;

    private GeoUtils() {
    }

    public static double distanceKm(
            BigDecimal latitudeA,
            BigDecimal longitudeA,
            BigDecimal latitudeB,
            BigDecimal longitudeB
    ) {
        double lat1 = Math.toRadians(latitudeA.doubleValue());
        double lon1 = Math.toRadians(longitudeA.doubleValue());
        double lat2 = Math.toRadians(latitudeB.doubleValue());
        double lon2 = Math.toRadians(longitudeB.doubleValue());

        double deltaLat = lat2 - lat1;
        double deltaLon = lon2 - lon1;
        double a = Math.pow(Math.sin(deltaLat / 2), 2)
                + Math.cos(lat1) * Math.cos(lat2) * Math.pow(Math.sin(deltaLon / 2), 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return EARTH_RADIUS_KM * c;
    }
}
