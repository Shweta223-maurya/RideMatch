package com.ridematching.matching;

import java.util.UUID;

public record NearbyDriver(
        UUID driverId,
        double distanceKm
) {
}