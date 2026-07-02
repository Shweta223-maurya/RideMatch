package com.ridematching.driver.service;

import com.ridematching.common.exception.BadRequestException;
import com.ridematching.common.exception.ResourceNotFoundException;
import com.ridematching.driver.dto.DriverResponse;
import com.ridematching.driver.entity.DriverProfile;
import com.ridematching.driver.entity.DriverStatus;
import com.ridematching.driver.repository.DriverProfileRepository;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DriverService {

    private static final Logger log = LoggerFactory.getLogger(DriverService.class);

    private final DriverProfileRepository driverProfileRepository;
    private final DriverAvailabilityCache driverAvailabilityCache;

    public DriverService(
            DriverProfileRepository driverProfileRepository,
            DriverAvailabilityCache driverAvailabilityCache
    ) {
        this.driverProfileRepository = driverProfileRepository;
        this.driverAvailabilityCache = driverAvailabilityCache;
    }

    @Transactional(readOnly = true)
    public DriverResponse getCurrentDriver(UUID userId) {
        return DriverResponse.from(findDriverByUserId(userId));
    }

    @Transactional
    public DriverResponse updateStatus(UUID userId, DriverStatus status) {
        if (status == DriverStatus.ON_RIDE) {
            throw new BadRequestException("Drivers cannot manually set ON_RIDE status");
        }

        DriverProfile driver = findDriverByUserId(userId);
        driver.updateStatus(status);

        if (status == DriverStatus.ONLINE) {
            driverAvailabilityCache.markAvailable(driver.getId());
        } else {
            driverAvailabilityCache.markUnavailable(driver.getId());
        }

        log.info("Updated driver status: driverId={}, status={}", driver.getId(), status);
        return DriverResponse.from(driver);
    }

    DriverProfile findDriverByUserId(UUID userId) {
        return driverProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Driver profile not found"));
    }
}
