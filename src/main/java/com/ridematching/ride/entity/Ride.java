package com.ridematching.ride.entity;

import com.ridematching.common.entity.BaseEntity;
import com.ridematching.driver.entity.DriverProfile;
import com.ridematching.rider.entity.RiderProfile;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "rides")
public class Ride extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rider_id", nullable = false)
    private RiderProfile rider;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "driver_id")
    private DriverProfile driver;

    @Column(nullable = false)
    private BigDecimal pickupLatitude;

    @Column(nullable = false)
    private BigDecimal pickupLongitude;

    @Column(nullable = false)
    private BigDecimal dropoffLatitude;

    @Column(nullable = false)
    private BigDecimal dropoffLongitude;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RideStatus status = RideStatus.REQUESTED;

    @Column(nullable = false)
    private Instant requestedAt;

    private Instant driverAssignedAt;

    private Instant startedAt;

    private Instant completedAt;

    private Instant cancelledAt;

    protected Ride() {
    }

    public Ride(
            RiderProfile rider,
            BigDecimal pickupLatitude,
            BigDecimal pickupLongitude,
            BigDecimal dropoffLatitude,
            BigDecimal dropoffLongitude,
            Instant requestedAt
    ) {
        this.rider = rider;
        this.pickupLatitude = pickupLatitude;
        this.pickupLongitude = pickupLongitude;
        this.dropoffLatitude = dropoffLatitude;
        this.dropoffLongitude = dropoffLongitude;
        this.requestedAt = requestedAt;
    }

    public void assignDriver(DriverProfile driver, Instant assignedAt) {
        this.driver = driver;
        this.status = RideStatus.DRIVER_ASSIGNED;
        this.driverAssignedAt = assignedAt;
    }

    public void accept() {
        this.status = RideStatus.ACCEPTED;
    }

    public void reject() {
        this.driver = null;
        this.status = RideStatus.REJECTED;
    }

    public void start(Instant startedAt) {
        this.status = RideStatus.STARTED;
        this.startedAt = startedAt;
    }

    public void complete(Instant completedAt) {
        this.status = RideStatus.COMPLETED;
        this.completedAt = completedAt;
    }

    public void cancel(Instant cancelledAt) {
        this.status = RideStatus.CANCELLED;
        this.cancelledAt = cancelledAt;
    }

    public RiderProfile getRider() {
        return rider;
    }

    public DriverProfile getDriver() {
        return driver;
    }

    public BigDecimal getPickupLatitude() {
        return pickupLatitude;
    }

    public BigDecimal getPickupLongitude() {
        return pickupLongitude;
    }

    public BigDecimal getDropoffLatitude() {
        return dropoffLatitude;
    }

    public BigDecimal getDropoffLongitude() {
        return dropoffLongitude;
    }

    public RideStatus getStatus() {
        return status;
    }

    public Instant getRequestedAt() {
        return requestedAt;
    }

    public Instant getDriverAssignedAt() {
        return driverAssignedAt;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public Instant getCancelledAt() {
        return cancelledAt;
    }
}
