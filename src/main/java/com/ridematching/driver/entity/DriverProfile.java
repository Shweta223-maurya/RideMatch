package com.ridematching.driver.entity;

import com.ridematching.common.entity.BaseEntity;
import com.ridematching.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "driver_profiles")
public class DriverProfile extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(nullable = false, unique = true)
    private String licenseNumber;

    @Column(nullable = false, unique = true)
    private String vehicleNumber;

    private String vehicleModel;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DriverStatus status = DriverStatus.OFFLINE;

    private BigDecimal currentLatitude;

    private BigDecimal currentLongitude;

    private Instant lastLocationUpdatedAt;

    protected DriverProfile() {
    }

    public DriverProfile(User user, String licenseNumber, String vehicleNumber, String vehicleModel) {
        this.user = user;
        this.licenseNumber = licenseNumber;
        this.vehicleNumber = vehicleNumber;
        this.vehicleModel = vehicleModel;
    }

    public void updateStatus(DriverStatus status) {
        this.status = status;
    }

    public void updateLocation(BigDecimal latitude, BigDecimal longitude, Instant updatedAt) {
        this.currentLatitude = latitude;
        this.currentLongitude = longitude;
        this.lastLocationUpdatedAt = updatedAt;
    }

    public User getUser() {
        return user;
    }

    public String getLicenseNumber() {
        return licenseNumber;
    }

    public String getVehicleNumber() {
        return vehicleNumber;
    }

    public String getVehicleModel() {
        return vehicleModel;
    }

    public DriverStatus getStatus() {
        return status;
    }

    public BigDecimal getCurrentLatitude() {
        return currentLatitude;
    }

    public BigDecimal getCurrentLongitude() {
        return currentLongitude;
    }

    public Instant getLastLocationUpdatedAt() {
        return lastLocationUpdatedAt;
    }
}
