package com.ridematching.driver.controller;

import com.ridematching.auth.service.AppUserDetails;
import com.ridematching.driver.dto.DriverLocationUpdateRequest;
import com.ridematching.driver.dto.DriverResponse;
import com.ridematching.driver.dto.DriverStatusUpdateRequest;
import com.ridematching.driver.service.DriverLocationService;
import com.ridematching.driver.service.DriverService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/drivers/me")
@PreAuthorize("hasRole('DRIVER')")
public class DriverController {

    private final DriverService driverService;
    private final DriverLocationService driverLocationService;

    public DriverController(DriverService driverService, DriverLocationService driverLocationService) {
        this.driverService = driverService;
        this.driverLocationService = driverLocationService;
    }

    @Operation(summary = "Get the authenticated driver's profile")
    @GetMapping
    public DriverResponse getCurrentDriver(@AuthenticationPrincipal AppUserDetails currentUser) {
        return driverService.getCurrentDriver(currentUser.getUserId());
    }

    @Operation(summary = "Update the authenticated driver's online/offline status")
    @PatchMapping("/status")
    public DriverResponse updateStatus(
            @AuthenticationPrincipal AppUserDetails currentUser,
            @Valid @RequestBody DriverStatusUpdateRequest request
    ) {
        return driverService.updateStatus(currentUser.getUserId(), request.status());
    }

    @Operation(summary = "Update the authenticated driver's current location")
    @PutMapping("/location")
    public DriverResponse updateLocation(
            @AuthenticationPrincipal AppUserDetails currentUser,
            @Valid @RequestBody DriverLocationUpdateRequest request
    ) {
        return driverLocationService.updateLocation(currentUser.getUserId(), request);
    }
}
