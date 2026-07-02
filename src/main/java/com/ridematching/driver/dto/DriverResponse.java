package com.ridematching.driver.dto;

import com.ridematching.driver.entity.DriverProfile;
import com.ridematching.driver.entity.DriverStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record DriverResponse(
        UUID driverId,
        UUID userId,
        String fullName,
        String email,
        String phoneNumber,
        String licenseNumber,
        String vehicleNumber,
        String vehicleModel,
        DriverStatus status,
        BigDecimal currentLatitude,
        BigDecimal currentLongitude,
        Instant lastLocationUpdatedAt
) {
    public static DriverResponse from(DriverProfile driver) {
        return new DriverResponse(
                driver.getId(),
                driver.getUser().getId(),
                driver.getUser().getFullName(),
                driver.getUser().getEmail(),
                driver.getUser().getPhoneNumber(),
                driver.getLicenseNumber(),
                driver.getVehicleNumber(),
                driver.getVehicleModel(),
                driver.getStatus(),
                driver.getCurrentLatitude(),
                driver.getCurrentLongitude(),
                driver.getLastLocationUpdatedAt());
    }
}
