package com.ridematching.auth.controller;

import com.ridematching.auth.dto.AuthResponse;
import com.ridematching.auth.dto.LoginRequest;
import com.ridematching.auth.dto.RegisterDriverRequest;
import com.ridematching.auth.dto.RegisterRiderRequest;
import com.ridematching.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @Operation(summary = "Register a rider account")
    @PostMapping("/riders/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse registerRider(@Valid @RequestBody RegisterRiderRequest request) {
        return authService.registerRider(request);
    }

    @Operation(summary = "Register a driver account")
    @PostMapping("/drivers/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse registerDriver(@Valid @RequestBody RegisterDriverRequest request) {
        return authService.registerDriver(request);
    }

    @Operation(summary = "Login as a rider or driver")
    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }
}
