package com.ridematching.ride.dto;

import com.ridematching.ride.entity.RideEvent;
import com.ridematching.ride.entity.RideStatus;
import java.time.Instant;
import java.util.UUID;

public record RideEventResponseDto(
        UUID eventId,
        UUID rideId,
        String eventType,
        RideStatus previousStatus,
        RideStatus newStatus,
        UUID actorUserId,
        String message,
        Instant createdAt
) {
    public static RideEventResponseDto from(RideEvent event) {
        return new RideEventResponseDto(
                event.getId(),
                event.getRide().getId(),
                event.getEventType(),
                event.getPreviousStatus(),
                event.getNewStatus(),
                event.getActor() == null ? null : event.getActor().getId(),
                event.getMessage(),
                event.getCreatedAt());
    }
}
