package com.ridematching.rider.repository;

import com.ridematching.rider.entity.RiderProfile;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RiderProfileRepository extends JpaRepository<RiderProfile, UUID> {

    Optional<RiderProfile> findByUserId(UUID userId);
}
