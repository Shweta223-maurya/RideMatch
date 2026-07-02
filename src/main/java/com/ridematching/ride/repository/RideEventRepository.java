package com.ridematching.ride.repository;

import com.ridematching.ride.entity.RideEvent;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RideEventRepository extends JpaRepository<RideEvent, UUID> {

    List<RideEvent> findByRideIdOrderByCreatedAtAsc(UUID rideId);
}
