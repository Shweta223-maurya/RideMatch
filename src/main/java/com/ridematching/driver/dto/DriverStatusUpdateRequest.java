package com.ridematching.driver.dto;

import com.ridematching.driver.entity.DriverStatus;
import jakarta.validation.constraints.NotNull;

public record DriverStatusUpdateRequest(
        @NotNull DriverStatus status
) {
}
