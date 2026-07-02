package com.ridematching.driver.service;

import com.ridematching.driver.dto.DriverLocationCacheEntry;
import com.ridematching.driver.dto.DriverLocationUpdateRequest;
import com.ridematching.driver.dto.DriverResponse;
import com.ridematching.driver.entity.DriverProfile;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DriverLocationService {

    private static final Logger log = LoggerFactory.getLogger(DriverLocationService.class);

    private final DriverService driverService;
    private final DriverAvailabilityCache driverAvailabilityCache;

    public DriverLocationService(
            DriverService driverService,
            DriverAvailabilityCache driverAvailabilityCache
    ) {
        this.driverService = driverService;
        this.driverAvailabilityCache = driverAvailabilityCache;
    }

    @Transactional
    public DriverResponse updateLocation(UUID userId, DriverLocationUpdateRequest request) {
        DriverProfile driver = driverService.findDriverByUserId(userId);
        Instant now = Instant.now();
        driver.updateLocation(request.latitude(), request.longitude(), now);
        driverAvailabilityCache.cacheLocation(new DriverLocationCacheEntry(
        driver.getId(),
        request.latitude(),
        request.longitude(),
        now));

        driverAvailabilityCache.updateDriverLocation(
        driver.getId(),
        request.latitude().doubleValue(),
        request.longitude().doubleValue()
        );

        log.info("Updated driver location: driverId={}", driver.getId());
        return DriverResponse.from(driver);
    }
}
