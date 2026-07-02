package com.ridematching.ride.entity;

import com.ridematching.common.entity.BaseEntity;
import com.ridematching.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "ride_events")
public class RideEvent extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ride_id", nullable = false)
    private Ride ride;

    @Column(nullable = false)
    private String eventType;

    @Enumerated(EnumType.STRING)
    private RideStatus previousStatus;

    @Enumerated(EnumType.STRING)
    private RideStatus newStatus;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "actor_user_id")
    private User actor;

    private String message;

    protected RideEvent() {
    }

    public RideEvent(
            Ride ride,
            String eventType,
            RideStatus previousStatus,
            RideStatus newStatus,
            User actor,
            String message
    ) {
        this.ride = ride;
        this.eventType = eventType;
        this.previousStatus = previousStatus;
        this.newStatus = newStatus;
        this.actor = actor;
        this.message = message;
    }

    public Ride getRide() {
        return ride;
    }

    public String getEventType() {
        return eventType;
    }

    public RideStatus getPreviousStatus() {
        return previousStatus;
    }

    public RideStatus getNewStatus() {
        return newStatus;
    }

    public User getActor() {
        return actor;
    }

    public String getMessage() {
        return message;
    }
}
