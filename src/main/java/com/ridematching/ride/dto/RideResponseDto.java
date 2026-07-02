package com.ridematching.ride.dto;

import com.ridematching.driver.entity.DriverProfile;
import com.ridematching.ride.entity.Ride;
import com.ridematching.ride.entity.RideStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record RideResponseDto(
        UUID rideId,
        UUID riderId,
        UUID driverId,
        String driverName,
        String vehicleNumber,
        RideStatus status,
        BigDecimal pickupLatitude,
        BigDecimal pickupLongitude,
        BigDecimal dropoffLatitude,
        BigDecimal dropoffLongitude,
        Instant requestedAt,
        Instant driverAssignedAt,
        Instant startedAt,
        Instant completedAt,
        Instant cancelledAt
) {
    public static RideResponseDto from(Ride ride) {
        DriverProfile driver = ride.getDriver();
        return new RideResponseDto(
                ride.getId(),
                ride.getRider().getId(),
                driver == null ? null : driver.getId(),
                driver == null ? null : driver.getUser().getFullName(),
                driver == null ? null : driver.getVehicleNumber(),
                ride.getStatus(),
                ride.getPickupLatitude(),
                ride.getPickupLongitude(),
                ride.getDropoffLatitude(),
                ride.getDropoffLongitude(),
                ride.getRequestedAt(),
                ride.getDriverAssignedAt(),
                ride.getStartedAt(),
                ride.getCompletedAt(),
                ride.getCancelledAt());
    }
}
