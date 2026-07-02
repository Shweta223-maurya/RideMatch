package com.ridematching.ride.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ridematching.common.exception.BadRequestException;
import com.ridematching.common.exception.UnauthorizedActionException;
import com.ridematching.driver.entity.DriverProfile;
import com.ridematching.driver.entity.DriverStatus;
import com.ridematching.driver.repository.DriverProfileRepository;
import com.ridematching.driver.service.DriverAvailabilityCache;
import com.ridematching.matching.DriverCandidate;
import com.ridematching.matching.RideMatchingRequest;
import com.ridematching.matching.RideMatchingStrategy;
import com.ridematching.ride.dto.ActiveRideCacheEntry;
import com.ridematching.ride.dto.RideRequestDto;
import com.ridematching.ride.dto.RideResponseDto;
import com.ridematching.ride.entity.Ride;
import com.ridematching.ride.entity.RideStatus;
import com.ridematching.ride.repository.RideEventRepository;
import com.ridematching.ride.repository.RideRepository;
import com.ridematching.rider.entity.RiderProfile;
import com.ridematching.rider.repository.RiderProfileRepository;
import com.ridematching.user.entity.Role;
import com.ridematching.user.entity.User;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class RideServiceTest {

    @Mock
    private RiderProfileRepository riderProfileRepository;

    @Mock
    private DriverProfileRepository driverProfileRepository;

    @Mock
    private RideRepository rideRepository;

    @Mock
    private RideEventRepository rideEventRepository;

    @Mock
    private RideMatchingStrategy rideMatchingStrategy;

    @Mock
    private DriverAvailabilityCache driverAvailabilityCache;

    @Test
    void requestRideAssignsNearestDriverAndMarksDriverOnRide() {
        RideService rideService = rideService();
        UUID riderUserId = UUID.randomUUID();
        RiderProfile rider = riderProfile();
        DriverProfile driver = driverProfile();
        UUID driverId = driver.getId();
        RideRequestDto request = rideRequest();

        when(riderProfileRepository.findByUserId(riderUserId)).thenReturn(Optional.of(rider));
        when(rideRepository.existsByRiderIdAndStatusIn(any(), any())).thenReturn(false);
        when(rideMatchingStrategy.findNearestDriver(any(RideMatchingRequest.class)))
                .thenReturn(Optional.of(new DriverCandidate(
                        driverId,
                        0.12)));
        when(driverProfileRepository.findById(driverId)).thenReturn(Optional.of(driver));
        when(rideRepository.save(any(Ride.class))).thenAnswer(invocation -> {
            Ride ride = invocation.getArgument(0);
            ReflectionTestUtils.setField(ride, "id", UUID.randomUUID());
            return ride;
        });

        RideResponseDto response = rideService.requestRide(riderUserId, request);

        assertThat(response.status()).isEqualTo(RideStatus.DRIVER_ASSIGNED);
        assertThat(response.driverId()).isEqualTo(driverId);
        assertThat(driver.getStatus()).isEqualTo(DriverStatus.ON_RIDE);
        verify(driverAvailabilityCache).markUnavailable(driverId);
        verify(driverAvailabilityCache).cacheActiveRide(any(ActiveRideCacheEntry.class));
    }

    @Test
    void requestRideRejectsWhenRiderAlreadyHasActiveRide() {
        RideService rideService = rideService();
        UUID riderUserId = UUID.randomUUID();
        RiderProfile rider = riderProfile();

        when(riderProfileRepository.findByUserId(riderUserId)).thenReturn(Optional.of(rider));
        when(rideRepository.existsByRiderIdAndStatusIn(any(), any())).thenReturn(true);

        assertThatThrownBy(() -> rideService.requestRide(riderUserId, rideRequest()))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Rider already has an active ride");
    }

    @Test
    void requestRideRejectsWhenNoDriverIsAvailable() {
        RideService rideService = rideService();
        UUID riderUserId = UUID.randomUUID();
        RiderProfile rider = riderProfile();

        when(riderProfileRepository.findByUserId(riderUserId)).thenReturn(Optional.of(rider));
        when(rideRepository.existsByRiderIdAndStatusIn(any(), any())).thenReturn(false);
        when(rideMatchingStrategy.findNearestDriver(any(RideMatchingRequest.class))).thenReturn(Optional.empty());

        assertThatThrownBy(() -> rideService.requestRide(riderUserId, rideRequest()))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("No available drivers near pickup location");
    }

    @Test
    void requestRideUsesPickupCoordinatesForMatching() {
        RideService rideService = rideService();
        UUID riderUserId = UUID.randomUUID();
        RiderProfile rider = riderProfile();

        when(riderProfileRepository.findByUserId(riderUserId)).thenReturn(Optional.of(rider));
        when(rideRepository.existsByRiderIdAndStatusIn(any(), any())).thenReturn(false);
        when(rideMatchingStrategy.findNearestDriver(any(RideMatchingRequest.class))).thenReturn(Optional.empty());

        assertThatThrownBy(() -> rideService.requestRide(riderUserId, rideRequest()))
                .isInstanceOf(BadRequestException.class);

        ArgumentCaptor<RideMatchingRequest> captor = ArgumentCaptor.forClass(RideMatchingRequest.class);
        verify(rideMatchingStrategy).findNearestDriver(captor.capture());
        assertThat(captor.getValue().pickupLatitude()).isEqualByComparingTo("12.9716");
        assertThat(captor.getValue().pickupLongitude()).isEqualByComparingTo("77.5946");
    }

    @Test
    void acceptRideMovesAssignedRideToAccepted() {
        RideService rideService = rideService();
        UUID driverUserId = UUID.randomUUID();
        DriverProfile driver = driverProfile();
        Ride ride = assignedRide(driver);

        when(driverProfileRepository.findByUserId(driverUserId)).thenReturn(Optional.of(driver));
        when(rideRepository.findById(ride.getId())).thenReturn(Optional.of(ride));

        RideResponseDto response = rideService.acceptRide(driverUserId, ride.getId());

        assertThat(response.status()).isEqualTo(RideStatus.ACCEPTED);
        assertThat(response.driverId()).isEqualTo(driver.getId());
        verify(driverAvailabilityCache).cacheActiveRide(any(ActiveRideCacheEntry.class));
    }

    @Test
    void acceptRideRejectsUnassignedDriver() {
        RideService rideService = rideService();
        UUID driverUserId = UUID.randomUUID();
        DriverProfile assignedDriver = driverProfile();
        DriverProfile otherDriver = driverProfile();
        Ride ride = assignedRide(assignedDriver);

        when(driverProfileRepository.findByUserId(driverUserId)).thenReturn(Optional.of(otherDriver));
        when(rideRepository.findById(ride.getId())).thenReturn(Optional.of(ride));

        assertThatThrownBy(() -> rideService.acceptRide(driverUserId, ride.getId()))
                .isInstanceOf(UnauthorizedActionException.class)
                .hasMessage("Only the assigned driver can perform this ride action");
    }

    @Test
    void rejectRideRematchesToReplacementDriver() {
        RideService rideService = rideService();
        UUID driverUserId = UUID.randomUUID();
        DriverProfile rejectingDriver = driverProfile();
        DriverProfile replacementDriver = driverProfile();
        Ride ride = assignedRide(rejectingDriver);

        when(driverProfileRepository.findByUserId(driverUserId)).thenReturn(Optional.of(rejectingDriver));
        when(rideRepository.findById(ride.getId())).thenReturn(Optional.of(ride));
        when(rideMatchingStrategy.findNearestDriver(any(RideMatchingRequest.class)))
                .thenReturn(Optional.of(new DriverCandidate(
                        replacementDriver.getId(),
                        1.2)));
        when(driverProfileRepository.findById(replacementDriver.getId())).thenReturn(Optional.of(replacementDriver));

        RideResponseDto response = rideService.rejectRide(driverUserId, ride.getId());

        assertThat(response.status()).isEqualTo(RideStatus.DRIVER_ASSIGNED);
        assertThat(response.driverId()).isEqualTo(replacementDriver.getId());
        assertThat(rejectingDriver.getStatus()).isEqualTo(DriverStatus.ONLINE);
        assertThat(replacementDriver.getStatus()).isEqualTo(DriverStatus.ON_RIDE);
        verify(driverAvailabilityCache).clearActiveRide(ride.getId(), ride.getRider().getId(), rejectingDriver.getId());
        verify(driverAvailabilityCache).markAvailable(rejectingDriver.getId());
        verify(driverAvailabilityCache).markUnavailable(replacementDriver.getId());
        verify(driverAvailabilityCache).cacheActiveRide(any(ActiveRideCacheEntry.class));
    }

    @Test
    void rejectRideMarksRideRejectedWhenNoReplacementExists() {
        RideService rideService = rideService();
        UUID driverUserId = UUID.randomUUID();
        DriverProfile rejectingDriver = driverProfile();
        Ride ride = assignedRide(rejectingDriver);

        when(driverProfileRepository.findByUserId(driverUserId)).thenReturn(Optional.of(rejectingDriver));
        when(rideRepository.findById(ride.getId())).thenReturn(Optional.of(ride));
        when(rideMatchingStrategy.findNearestDriver(any(RideMatchingRequest.class))).thenReturn(Optional.empty());

        RideResponseDto response = rideService.rejectRide(driverUserId, ride.getId());

        assertThat(response.status()).isEqualTo(RideStatus.REJECTED);
        assertThat(response.driverId()).isNull();
        assertThat(rejectingDriver.getStatus()).isEqualTo(DriverStatus.ONLINE);
        verify(driverAvailabilityCache).clearActiveRide(ride.getId(), ride.getRider().getId(), rejectingDriver.getId());
        verify(driverAvailabilityCache).markAvailable(rejectingDriver.getId());
    }

    @Test
    void startRideMovesAcceptedRideToStarted() {
        RideService rideService = rideService();
        UUID driverUserId = UUID.randomUUID();
        DriverProfile driver = driverProfile();
        Ride ride = assignedRide(driver);
        ride.accept();

        when(driverProfileRepository.findByUserId(driverUserId)).thenReturn(Optional.of(driver));
        when(rideRepository.findById(ride.getId())).thenReturn(Optional.of(ride));

        RideResponseDto response = rideService.startRide(driverUserId, ride.getId());

        assertThat(response.status()).isEqualTo(RideStatus.STARTED);
        assertThat(response.driverId()).isEqualTo(driver.getId());
        assertThat(response.requestedAt()).isNotNull();
        verify(driverAvailabilityCache).cacheActiveRide(any(ActiveRideCacheEntry.class));
    }

    @Test
    void completeRideClosesRideAndReturnsDriverToAvailablePool() {
        RideService rideService = rideService();
        UUID driverUserId = UUID.randomUUID();
        DriverProfile driver = driverProfile();
        Ride ride = assignedRide(driver);
        ride.accept();
        ride.start(Instant.now());

        when(driverProfileRepository.findByUserId(driverUserId)).thenReturn(Optional.of(driver));
        when(rideRepository.findById(ride.getId())).thenReturn(Optional.of(ride));

        RideResponseDto response = rideService.completeRide(driverUserId, ride.getId());

        assertThat(response.status()).isEqualTo(RideStatus.COMPLETED);
        assertThat(driver.getStatus()).isEqualTo(DriverStatus.ONLINE);
        verify(driverAvailabilityCache).markAvailable(driver.getId());
        verify(driverAvailabilityCache).clearActiveRide(ride.getId(), ride.getRider().getId(), driver.getId());
    }

    @Test
    void cancelRideClosesRideAndReturnsAssignedDriverToAvailablePool() {
        RideService rideService = rideService();
        UUID riderUserId = UUID.randomUUID();
        RiderProfile rider = riderProfile();
        DriverProfile driver = driverProfile();
        Ride ride = new Ride(
                rider,
                new BigDecimal("12.9716"),
                new BigDecimal("77.5946"),
                new BigDecimal("12.9352"),
                new BigDecimal("77.6245"),
                Instant.now());
        ReflectionTestUtils.setField(ride, "id", UUID.randomUUID());
        ride.assignDriver(driver, Instant.now());

        when(riderProfileRepository.findByUserId(riderUserId)).thenReturn(Optional.of(rider));
        when(rideRepository.findById(ride.getId())).thenReturn(Optional.of(ride));

        RideResponseDto response = rideService.cancelRide(riderUserId, ride.getId());

        assertThat(response.status()).isEqualTo(RideStatus.CANCELLED);
        assertThat(driver.getStatus()).isEqualTo(DriverStatus.ONLINE);
        verify(driverAvailabilityCache).markAvailable(driver.getId());
        verify(driverAvailabilityCache).clearActiveRide(ride.getId(), rider.getId(), driver.getId());
    }

    @Test
    void cancelRideRejectsStartedRide() {
        RideService rideService = rideService();
        UUID riderUserId = UUID.randomUUID();
        RiderProfile rider = riderProfile();
        DriverProfile driver = driverProfile();
        Ride ride = new Ride(
                rider,
                new BigDecimal("12.9716"),
                new BigDecimal("77.5946"),
                new BigDecimal("12.9352"),
                new BigDecimal("77.6245"),
                Instant.now());
        ReflectionTestUtils.setField(ride, "id", UUID.randomUUID());
        ride.assignDriver(driver, Instant.now());
        ride.accept();
        ride.start(Instant.now());

        when(riderProfileRepository.findByUserId(riderUserId)).thenReturn(Optional.of(rider));
        when(rideRepository.findById(ride.getId())).thenReturn(Optional.of(ride));

        assertThatThrownBy(() -> rideService.cancelRide(riderUserId, ride.getId()))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Started or completed rides cannot be cancelled");
    }

    @Test
    void getRideHistoryUsesRiderHistoryQueryForRiders() {
        RideService rideService = rideService();
        UUID userId = UUID.randomUUID();
        when(rideRepository.findHistoryByRiderUserId(userId)).thenReturn(List.of());

        List<RideResponseDto> history = rideService.getRideHistory(userId, Role.RIDER);

        assertThat(history).isEmpty();
        verify(rideRepository).findHistoryByRiderUserId(userId);
    }

    private RideService rideService() {
        return new RideService(
                riderProfileRepository,
                driverProfileRepository,
                rideRepository,
                rideEventRepository,
                rideMatchingStrategy,
                driverAvailabilityCache);
    }

    private RideRequestDto rideRequest() {
        return new RideRequestDto(
                new BigDecimal("12.9716"),
                new BigDecimal("77.5946"),
                new BigDecimal("12.9352"),
                new BigDecimal("77.6245"));
    }

    private RiderProfile riderProfile() {
        User user = new User("rider@example.com", "hash", "Riya Rider", "9999999999", Role.RIDER);
        RiderProfile rider = new RiderProfile(user);
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        ReflectionTestUtils.setField(rider, "id", UUID.randomUUID());
        return rider;
    }

    private DriverProfile driverProfile() {
        User user = new User("driver@example.com", "hash", "Dev Driver", "8888888888", Role.DRIVER);
        DriverProfile driver = new DriverProfile(user, "DL-12345", "KA01AB1234", "Honda City");
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        ReflectionTestUtils.setField(driver, "id", UUID.randomUUID());
        return driver;
    }

    private Ride assignedRide(DriverProfile driver) {
        Ride ride = new Ride(
                riderProfile(),
                new BigDecimal("12.9716"),
                new BigDecimal("77.5946"),
                new BigDecimal("12.9352"),
                new BigDecimal("77.6245"),
                Instant.now());
        ReflectionTestUtils.setField(ride, "id", UUID.randomUUID());
        ride.assignDriver(driver, Instant.now());
        return ride;
    }
}
