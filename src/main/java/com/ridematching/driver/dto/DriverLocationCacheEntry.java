package com.ridematching.driver.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record DriverLocationCacheEntry(
        UUID driverId,
        BigDecimal latitude,
        BigDecimal longitude,
        Instant updatedAt
) {
}
