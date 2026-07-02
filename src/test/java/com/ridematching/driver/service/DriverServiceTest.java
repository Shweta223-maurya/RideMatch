package com.ridematching.driver.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ridematching.common.exception.BadRequestException;
import com.ridematching.driver.dto.DriverResponse;
import com.ridematching.driver.entity.DriverProfile;
import com.ridematching.driver.entity.DriverStatus;
import com.ridematching.driver.repository.DriverProfileRepository;
import com.ridematching.user.entity.Role;
import com.ridematching.user.entity.User;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class DriverServiceTest {

    @Mock
    private DriverProfileRepository driverProfileRepository;

    @Mock
    private DriverAvailabilityCache driverAvailabilityCache;

    @Test
    void updateStatusOnlineMarksDriverAvailable() {
        DriverService driverService = new DriverService(driverProfileRepository, driverAvailabilityCache);
        UUID userId = UUID.randomUUID();
        DriverProfile driver = driverProfile();
        UUID driverId = driver.getId();

        when(driverProfileRepository.findByUserId(userId)).thenReturn(Optional.of(driver));

        DriverResponse response = driverService.updateStatus(userId, DriverStatus.ONLINE);

        assertThat(response.status()).isEqualTo(DriverStatus.ONLINE);
        verify(driverAvailabilityCache).markAvailable(driverId);
    }

    @Test
    void updateStatusOfflineMarksDriverUnavailable() {
        DriverService driverService = new DriverService(driverProfileRepository, driverAvailabilityCache);
        UUID userId = UUID.randomUUID();
        DriverProfile driver = driverProfile();
        UUID driverId = driver.getId();

        when(driverProfileRepository.findByUserId(userId)).thenReturn(Optional.of(driver));

        DriverResponse response = driverService.updateStatus(userId, DriverStatus.OFFLINE);

        assertThat(response.status()).isEqualTo(DriverStatus.OFFLINE);
        verify(driverAvailabilityCache).markUnavailable(driverId);
    }

    @Test
    void updateStatusRejectsManualOnRideStatus() {
        DriverService driverService = new DriverService(driverProfileRepository, driverAvailabilityCache);

        assertThatThrownBy(() -> driverService.updateStatus(UUID.randomUUID(), DriverStatus.ON_RIDE))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Drivers cannot manually set ON_RIDE status");
    }

    static DriverProfile driverProfile() {
        User user = new User(
                "driver@example.com",
                "hashed-password",
                "Dev Driver",
                "8888888888",
                Role.DRIVER);
        DriverProfile driver = new DriverProfile(user, "DL-12345", "KA01AB1234", "Honda City");
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        ReflectionTestUtils.setField(driver, "id", UUID.randomUUID());
        return driver;
    }
}
