package com.ridematching.ride.dto;

import com.ridematching.ride.entity.RideStatus;
import java.time.Instant;
import java.util.UUID;

public record ActiveRideCacheEntry(
        UUID rideId,
        UUID riderId,
        UUID driverId,
        RideStatus status,
        Instant updatedAt
) {
}
