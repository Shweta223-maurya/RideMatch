package com.ridematching.ride.service;

import com.ridematching.common.exception.BadRequestException;
import com.ridematching.common.exception.ResourceNotFoundException;
import com.ridematching.common.exception.UnauthorizedActionException;
import com.ridematching.driver.entity.DriverProfile;
import com.ridematching.driver.entity.DriverStatus;
import com.ridematching.driver.repository.DriverProfileRepository;
import com.ridematching.driver.service.DriverAvailabilityCache;
import com.ridematching.matching.DriverCandidate;
import com.ridematching.matching.RideMatchingRequest;
import com.ridematching.matching.RideMatchingStrategy;
import com.ridematching.ride.dto.ActiveRideCacheEntry;
import com.ridematching.ride.dto.RideEventResponseDto;
import com.ridematching.ride.dto.RideRequestDto;
import com.ridematching.ride.dto.RideResponseDto;
import com.ridematching.ride.entity.Ride;
import com.ridematching.ride.entity.RideEvent;
import com.ridematching.ride.entity.RideStatus;
import com.ridematching.ride.repository.RideEventRepository;
import com.ridematching.ride.repository.RideRepository;
import com.ridematching.rider.entity.RiderProfile;
import com.ridematching.rider.repository.RiderProfileRepository;
import com.ridematching.user.entity.Role;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RideService {

    private static final Logger log = LoggerFactory.getLogger(RideService.class);
    private static final List<RideStatus> ACTIVE_RIDE_STATUSES = List.of(
            RideStatus.REQUESTED,
            RideStatus.DRIVER_ASSIGNED,
            RideStatus.ACCEPTED,
            RideStatus.STARTED);

    private final RiderProfileRepository riderProfileRepository;
    private final DriverProfileRepository driverProfileRepository;
    private final RideRepository rideRepository;
    private final RideEventRepository rideEventRepository;
    private final RideMatchingStrategy rideMatchingStrategy;
    private final DriverAvailabilityCache driverAvailabilityCache;

    public RideService(
            RiderProfileRepository riderProfileRepository,
            DriverProfileRepository driverProfileRepository,
            RideRepository rideRepository,
            RideEventRepository rideEventRepository,
            RideMatchingStrategy rideMatchingStrategy,
            DriverAvailabilityCache driverAvailabilityCache
    ) {
        this.riderProfileRepository = riderProfileRepository;
        this.driverProfileRepository = driverProfileRepository;
        this.rideRepository = rideRepository;
        this.rideEventRepository = rideEventRepository;
        this.rideMatchingStrategy = rideMatchingStrategy;
        this.driverAvailabilityCache = driverAvailabilityCache;
    }

    @Transactional
    public RideResponseDto requestRide(UUID riderUserId, RideRequestDto request) {
        RiderProfile rider = riderProfileRepository.findByUserId(riderUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Rider profile not found"));

        if (rideRepository.existsByRiderIdAndStatusIn(rider.getId(), ACTIVE_RIDE_STATUSES)) {
            throw new BadRequestException("Rider already has an active ride");
        }

        DriverCandidate candidate = rideMatchingStrategy.findNearestDriver(new RideMatchingRequest(
                        request.pickupLatitude(),
                        request.pickupLongitude()))
                .orElseThrow(() -> new BadRequestException("No available drivers near pickup location"));

        DriverProfile driver = driverProfileRepository.findById(candidate.driverId())
                .orElseThrow(() -> new ResourceNotFoundException("Matched driver profile not found"));

        Instant now = Instant.now();
        Ride ride = new Ride(
                rider,
                request.pickupLatitude(),
                request.pickupLongitude(),
                request.dropoffLatitude(),
                request.dropoffLongitude(),
                now);
        ride.assignDriver(driver, now);

        driver.updateStatus(DriverStatus.ON_RIDE);
        driverAvailabilityCache.markUnavailable(driver.getId());

        Ride savedRide = rideRepository.save(ride);
        recordEvent(savedRide, "RIDE_REQUESTED", RideStatus.REQUESTED, savedRide.getStatus(), rider.getUser(),
                "Ride requested and driver assigned");
        driverAvailabilityCache.cacheActiveRide(new ActiveRideCacheEntry(
                savedRide.getId(),
                rider.getId(),
                driver.getId(),
                savedRide.getStatus(),
                now));

        log.info(
                "Ride requested and driver assigned: rideId={}, riderId={}, driverId={}, distanceKm={}",
                savedRide.getId(),
                rider.getId(),
                driver.getId(),
                candidate.distanceKm());
        return RideResponseDto.from(savedRide);
    }

    @Transactional
    public RideResponseDto acceptRide(UUID driverUserId, UUID rideId) {
        DriverProfile driver = findDriverByUserId(driverUserId);
        Ride ride = findRide(rideId);
        validateAssignedDriver(ride, driver);
        validateRideStatus(ride, RideStatus.DRIVER_ASSIGNED, "Only assigned rides can be accepted");

        RideStatus previousStatus = ride.getStatus();
        ride.accept();
        recordEvent(ride, "RIDE_ACCEPTED", previousStatus, ride.getStatus(), driver.getUser(), "Driver accepted ride");
        driverAvailabilityCache.cacheActiveRide(new ActiveRideCacheEntry(
                ride.getId(),
                ride.getRider().getId(),
                driver.getId(),
                ride.getStatus(),
                Instant.now()));

        log.info("Ride accepted: rideId={}, driverId={}", ride.getId(), driver.getId());
        return RideResponseDto.from(ride);
    }

    @Transactional
    public RideResponseDto rejectRide(UUID driverUserId, UUID rideId) {
        DriverProfile rejectingDriver = findDriverByUserId(driverUserId);
        Ride ride = findRide(rideId);
        validateAssignedDriver(ride, rejectingDriver);
        validateRideStatus(ride, RideStatus.DRIVER_ASSIGNED, "Only assigned rides can be rejected");

        RideStatus previousStatus = ride.getStatus();
        driverAvailabilityCache.clearActiveRide(ride.getId(), ride.getRider().getId(), rejectingDriver.getId());

        DriverCandidate replacementCandidate = rideMatchingStrategy.findNearestDriver(new RideMatchingRequest(
                ride.getPickupLatitude(),
                ride.getPickupLongitude())).orElse(null);

        rejectingDriver.updateStatus(DriverStatus.ONLINE);
        driverAvailabilityCache.markAvailable(rejectingDriver.getId());

        if (replacementCandidate == null) {
            ride.reject();
            recordEvent(ride, "RIDE_REJECTED", previousStatus, ride.getStatus(), rejectingDriver.getUser(),
                    "Driver rejected ride and no replacement driver was available");
            log.info("Ride rejected with no replacement driver: rideId={}, driverId={}", ride.getId(), rejectingDriver.getId());
            return RideResponseDto.from(ride);
        }

        DriverProfile replacementDriver = driverProfileRepository.findById(replacementCandidate.driverId())
                .orElseThrow(() -> new ResourceNotFoundException("Matched replacement driver profile not found"));

        Instant now = Instant.now();
        ride.assignDriver(replacementDriver, now);
        replacementDriver.updateStatus(DriverStatus.ON_RIDE);
        driverAvailabilityCache.markUnavailable(replacementDriver.getId());
        recordEvent(ride, "RIDE_REMATCHED", previousStatus, ride.getStatus(), rejectingDriver.getUser(),
                "Driver rejected ride and replacement driver was assigned");
        driverAvailabilityCache.cacheActiveRide(new ActiveRideCacheEntry(
                ride.getId(),
                ride.getRider().getId(),
                replacementDriver.getId(),
                ride.getStatus(),
                now));

        log.info(
                "Ride rematched after rejection: rideId={}, rejectingDriverId={}, replacementDriverId={}",
                ride.getId(),
                rejectingDriver.getId(),
                replacementDriver.getId());
        return RideResponseDto.from(ride);
    }

    @Transactional
    public RideResponseDto startRide(UUID driverUserId, UUID rideId) {
        DriverProfile driver = findDriverByUserId(driverUserId);
        Ride ride = findRide(rideId);
        validateAssignedDriver(ride, driver);
        validateRideStatus(ride, RideStatus.ACCEPTED, "Only accepted rides can be started");

        RideStatus previousStatus = ride.getStatus();
        ride.start(Instant.now());
        recordEvent(ride, "RIDE_STARTED", previousStatus, ride.getStatus(), driver.getUser(), "Driver started ride");
        cacheActiveRide(ride, driver);

        log.info("Ride started: rideId={}, driverId={}", ride.getId(), driver.getId());
        return RideResponseDto.from(ride);
    }

    @Transactional
    public RideResponseDto completeRide(UUID driverUserId, UUID rideId) {
        DriverProfile driver = findDriverByUserId(driverUserId);
        Ride ride = findRide(rideId);
        validateAssignedDriver(ride, driver);
        validateRideStatus(ride, RideStatus.STARTED, "Only started rides can be completed");

        RideStatus previousStatus = ride.getStatus();
        ride.complete(Instant.now());
        driver.updateStatus(DriverStatus.ONLINE);
        driverAvailabilityCache.markAvailable(driver.getId());
        driverAvailabilityCache.clearActiveRide(ride.getId(), ride.getRider().getId(), driver.getId());
        recordEvent(ride, "RIDE_COMPLETED", previousStatus, ride.getStatus(), driver.getUser(), "Driver completed ride");

        log.info("Ride completed: rideId={}, driverId={}", ride.getId(), driver.getId());
        return RideResponseDto.from(ride);
    }

    @Transactional
    public RideResponseDto cancelRide(UUID riderUserId, UUID rideId) {
        RiderProfile rider = riderProfileRepository.findByUserId(riderUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Rider profile not found"));
        Ride ride = findRide(rideId);
        validateRideRider(ride, rider);
        if (ride.getStatus() == RideStatus.STARTED || ride.getStatus() == RideStatus.COMPLETED) {
            throw new BadRequestException("Started or completed rides cannot be cancelled");
        }
        if (ride.getStatus() == RideStatus.CANCELLED || ride.getStatus() == RideStatus.REJECTED) {
            throw new BadRequestException("Ride is already closed");
        }

        RideStatus previousStatus = ride.getStatus();
        DriverProfile driver = ride.getDriver();
        ride.cancel(Instant.now());
        if (driver != null) {
            driver.updateStatus(DriverStatus.ONLINE);
            driverAvailabilityCache.markAvailable(driver.getId());
            driverAvailabilityCache.clearActiveRide(ride.getId(), rider.getId(), driver.getId());
        }
        recordEvent(ride, "RIDE_CANCELLED", previousStatus, ride.getStatus(), rider.getUser(), "Rider cancelled ride");

        log.info("Ride cancelled: rideId={}, riderId={}", ride.getId(), rider.getId());
        return RideResponseDto.from(ride);
    }

    @Transactional(readOnly = true)
    public RideResponseDto getRide(UUID userId, Role role, UUID rideId) {
        Ride ride = findRide(rideId);
        validateRideParticipant(ride, userId, role);
        return RideResponseDto.from(ride);
    }

    @Transactional(readOnly = true)
    public List<RideResponseDto> getRideHistory(UUID userId, Role role) {
        List<Ride> rides = role == Role.RIDER
                ? rideRepository.findHistoryByRiderUserId(userId)
                : rideRepository.findHistoryByDriverUserId(userId);
        return rides.stream().map(RideResponseDto::from).toList();
    }

    @Transactional(readOnly = true)
    public List<RideEventResponseDto> getRideEvents(UUID userId, Role role, UUID rideId) {
        Ride ride = findRide(rideId);
        validateRideParticipant(ride, userId, role);
        return rideEventRepository.findByRideIdOrderByCreatedAtAsc(rideId).stream()
                .map(RideEventResponseDto::from)
                .toList();
    }

    private DriverProfile findDriverByUserId(UUID driverUserId) {
        return driverProfileRepository.findByUserId(driverUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Driver profile not found"));
    }

    private Ride findRide(UUID rideId) {
        return rideRepository.findById(rideId)
                .orElseThrow(() -> new ResourceNotFoundException("Ride not found"));
    }

    private void validateAssignedDriver(Ride ride, DriverProfile driver) {
        if (ride.getDriver() == null || !ride.getDriver().getId().equals(driver.getId())) {
            throw new UnauthorizedActionException("Only the assigned driver can perform this ride action");
        }
    }

    private void validateRideStatus(Ride ride, RideStatus expectedStatus, String message) {
        if (ride.getStatus() != expectedStatus) {
            throw new BadRequestException(message);
        }
    }

    private void validateRideRider(Ride ride, RiderProfile rider) {
        if (!ride.getRider().getId().equals(rider.getId())) {
            throw new UnauthorizedActionException("Only the rider who requested this ride can perform this action");
        }
    }

    private void validateRideParticipant(Ride ride, UUID userId, Role role) {
        boolean isRider = role == Role.RIDER && ride.getRider().getUser().getId().equals(userId);
        boolean isDriver = role == Role.DRIVER
                && ride.getDriver() != null
                && ride.getDriver().getUser().getId().equals(userId);
        if (!isRider && !isDriver) {
            throw new UnauthorizedActionException("You do not have access to this ride");
        }
    }

    private void cacheActiveRide(Ride ride, DriverProfile driver) {
        driverAvailabilityCache.cacheActiveRide(new ActiveRideCacheEntry(
                ride.getId(),
                ride.getRider().getId(),
                driver.getId(),
                ride.getStatus(),
                Instant.now()));
    }

    private void recordEvent(
            Ride ride,
            String eventType,
            RideStatus previousStatus,
            RideStatus newStatus,
            com.ridematching.user.entity.User actor,
            String message
    ) {
        rideEventRepository.save(new RideEvent(ride, eventType, previousStatus, newStatus, actor, message));
    }
}
