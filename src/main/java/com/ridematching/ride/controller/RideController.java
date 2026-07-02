package com.ridematching.ride.controller;

import com.ridematching.auth.service.AppUserDetails;
import com.ridematching.ride.dto.RideEventResponseDto;
import com.ridematching.ride.dto.RideRequestDto;
import com.ridematching.ride.dto.RideResponseDto;
import com.ridematching.ride.service.RideService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/rides")
public class RideController {

    private final RideService rideService;

    public RideController(RideService rideService) {
        this.rideService = rideService;
    }

    @Operation(summary = "Request a ride and assign the nearest available driver")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('RIDER')")
    public RideResponseDto requestRide(
            @AuthenticationPrincipal AppUserDetails currentUser,
            @Valid @RequestBody RideRequestDto request
    ) {
        return rideService.requestRide(currentUser.getUserId(), request);
    }

    @Operation(summary = "Accept an assigned ride")
    @PostMapping("/{rideId}/accept")
    @PreAuthorize("hasRole('DRIVER')")
    public RideResponseDto acceptRide(
            @AuthenticationPrincipal AppUserDetails currentUser,
            @PathVariable UUID rideId
    ) {
        return rideService.acceptRide(currentUser.getUserId(), rideId);
    }

    @Operation(summary = "Reject an assigned ride and try rematching")
    @PostMapping("/{rideId}/reject")
    @PreAuthorize("hasRole('DRIVER')")
    public RideResponseDto rejectRide(
            @AuthenticationPrincipal AppUserDetails currentUser,
            @PathVariable UUID rideId
    ) {
        return rideService.rejectRide(currentUser.getUserId(), rideId);
    }

    @Operation(summary = "Start an accepted ride")
    @PostMapping("/{rideId}/start")
    @PreAuthorize("hasRole('DRIVER')")
    public RideResponseDto startRide(
            @AuthenticationPrincipal AppUserDetails currentUser,
            @PathVariable UUID rideId
    ) {
        return rideService.startRide(currentUser.getUserId(), rideId);
    }

    @Operation(summary = "Complete a started ride")
    @PostMapping("/{rideId}/complete")
    @PreAuthorize("hasRole('DRIVER')")
    public RideResponseDto completeRide(
            @AuthenticationPrincipal AppUserDetails currentUser,
            @PathVariable UUID rideId
    ) {
        return rideService.completeRide(currentUser.getUserId(), rideId);
    }

    @Operation(summary = "Cancel a ride as the requesting rider")
    @PostMapping("/{rideId}/cancel")
    @PreAuthorize("hasRole('RIDER')")
    public RideResponseDto cancelRide(
            @AuthenticationPrincipal AppUserDetails currentUser,
            @PathVariable UUID rideId
    ) {
        return rideService.cancelRide(currentUser.getUserId(), rideId);
    }

    @Operation(summary = "Get authenticated rider or driver ride history")
    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('RIDER', 'DRIVER')")
    public List<RideResponseDto> getMyRideHistory(@AuthenticationPrincipal AppUserDetails currentUser) {
        return rideService.getRideHistory(currentUser.getUserId(), currentUser.getUser().getRole());
    }

    @Operation(summary = "Get ride details")
    @GetMapping("/{rideId}")
    @PreAuthorize("hasAnyRole('RIDER', 'DRIVER')")
    public RideResponseDto getRide(
            @AuthenticationPrincipal AppUserDetails currentUser,
            @PathVariable UUID rideId
    ) {
        return rideService.getRide(currentUser.getUserId(), currentUser.getUser().getRole(), rideId);
    }

    @Operation(summary = "Get ride lifecycle events")
    @GetMapping("/{rideId}/events")
    @PreAuthorize("hasAnyRole('RIDER', 'DRIVER')")
    public List<RideEventResponseDto> getRideEvents(
            @AuthenticationPrincipal AppUserDetails currentUser,
            @PathVariable UUID rideId
    ) {
        return rideService.getRideEvents(currentUser.getUserId(), currentUser.getUser().getRole(), rideId);
    }
}
