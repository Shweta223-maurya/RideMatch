package com.ridematching.matching;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.ridematching.driver.dto.DriverLocationCacheEntry;
import com.ridematching.driver.service.DriverAvailabilityCache;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NearestDriverMatchingStrategyTest {

    @Mock
    private DriverAvailabilityCache driverAvailabilityCache;

    @Test
    void findNearestDriverReturnsClosestAvailableDriverWithLocation() {
        NearestDriverMatchingStrategy strategy = new NearestDriverMatchingStrategy(driverAvailabilityCache);
        UUID nearDriverId = UUID.randomUUID();
        UUID farDriverId = UUID.randomUUID();

        when(driverAvailabilityCache.getAvailableDriverIds()).thenReturn(Set.of(nearDriverId, farDriverId));
        when(driverAvailabilityCache.getLocation(nearDriverId)).thenReturn(Optional.of(new DriverLocationCacheEntry(
                nearDriverId,
                new BigDecimal("12.9720"),
                new BigDecimal("77.5950"),
                Instant.now())));
        when(driverAvailabilityCache.getLocation(farDriverId)).thenReturn(Optional.of(new DriverLocationCacheEntry(
                farDriverId,
                new BigDecimal("13.0500"),
                new BigDecimal("77.7000"),
                Instant.now())));

        Optional<DriverCandidate> candidate = strategy.findNearestDriver(new RideMatchingRequest(
                new BigDecimal("12.9716"),
                new BigDecimal("77.5946")));

        assertThat(candidate).isPresent();
        assertThat(candidate.get().driverId()).isEqualTo(nearDriverId);
    }

    @Test
    void findNearestDriverReturnsEmptyWhenNoLocationsAreCached() {
        NearestDriverMatchingStrategy strategy = new NearestDriverMatchingStrategy(driverAvailabilityCache);
        UUID driverId = UUID.randomUUID();

        when(driverAvailabilityCache.getAvailableDriverIds()).thenReturn(Set.of(driverId));
        when(driverAvailabilityCache.getLocation(driverId)).thenReturn(Optional.empty());

        Optional<DriverCandidate> candidate = strategy.findNearestDriver(new RideMatchingRequest(
                new BigDecimal("12.9716"),
                new BigDecimal("77.5946")));

        assertThat(candidate).isEmpty();
    }
}
