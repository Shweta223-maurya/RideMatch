package com.ridematching.driver.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ridematching.driver.dto.DriverLocationCacheEntry;
import com.ridematching.driver.dto.DriverLocationUpdateRequest;
import com.ridematching.driver.dto.DriverResponse;
import com.ridematching.driver.entity.DriverProfile;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DriverLocationServiceTest {

    @Mock
    private DriverService driverService;

    @Mock
    private DriverAvailabilityCache driverAvailabilityCache;

    @Test
    void updateLocationPersistsAndCachesDriverLocation() {
        DriverLocationService driverLocationService = new DriverLocationService(
                driverService,
                driverAvailabilityCache);
        UUID userId = UUID.randomUUID();
        DriverProfile driver = DriverServiceTest.driverProfile();
        DriverLocationUpdateRequest request = new DriverLocationUpdateRequest(
                new BigDecimal("12.9716"),
                new BigDecimal("77.5946"));

        when(driverService.findDriverByUserId(userId)).thenReturn(driver);

        DriverResponse response = driverLocationService.updateLocation(userId, request);

        assertThat(response.currentLatitude()).isEqualByComparingTo("12.9716");
        assertThat(response.currentLongitude()).isEqualByComparingTo("77.5946");
        assertThat(response.lastLocationUpdatedAt()).isNotNull();
        verify(driverAvailabilityCache).cacheLocation(any(DriverLocationCacheEntry.class));
    }
}
