package com.ridematching.matching;

import com.ridematching.driver.service.DriverAvailabilityCache;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class NearestDriverMatchingStrategy implements RideMatchingStrategy {

    private static final double SEARCH_RADIUS_KM = 40.0;

    private final DriverAvailabilityCache driverAvailabilityCache;

    public NearestDriverMatchingStrategy(DriverAvailabilityCache driverAvailabilityCache) {
        this.driverAvailabilityCache = driverAvailabilityCache;
    }

    @Override
    public Optional<DriverCandidate> findNearestDriver(RideMatchingRequest request) {

        return driverAvailabilityCache.findNearbyDrivers(
                        request.pickupLatitude().doubleValue(),
                        request.pickupLongitude().doubleValue(),
                        SEARCH_RADIUS_KM
                )
                .stream()
                .findFirst()
                .map(driver -> new DriverCandidate(
                        driver.driverId(),
                        driver.distanceKm()
                ));
    }
}