package com.ridematching.ride.repository;

import com.ridematching.ride.entity.Ride;
import com.ridematching.ride.entity.RideStatus;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RideRepository extends JpaRepository<Ride, UUID> {

    boolean existsByRiderIdAndStatusIn(UUID riderId, Collection<RideStatus> statuses);

    @Query("select r from Ride r where r.rider.user.id = :userId order by r.requestedAt desc")
    List<Ride> findHistoryByRiderUserId(@Param("userId") UUID userId);

    @Query("select r from Ride r where r.driver.user.id = :userId order by r.requestedAt desc")
    List<Ride> findHistoryByDriverUserId(@Param("userId") UUID userId);
}
