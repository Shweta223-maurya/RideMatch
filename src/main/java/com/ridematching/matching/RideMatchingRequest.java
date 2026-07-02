package com.ridematching.matching;

import java.math.BigDecimal;

public record RideMatchingRequest(
        BigDecimal pickupLatitude,
        BigDecimal pickupLongitude
) {
}
