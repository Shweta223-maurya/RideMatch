package com.ridematching.matching;

import java.util.Optional;

public interface RideMatchingStrategy {

    Optional<DriverCandidate> findNearestDriver(RideMatchingRequest request);
}
