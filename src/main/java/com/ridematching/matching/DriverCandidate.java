package com.ridematching.matching;

import java.util.UUID;

public record DriverCandidate(
        UUID driverId,
        double distanceKm
) {
}