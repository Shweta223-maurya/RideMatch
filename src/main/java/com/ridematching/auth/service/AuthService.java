package com.ridematching.auth.service;

import com.ridematching.auth.dto.AuthResponse;
import com.ridematching.auth.dto.LoginRequest;
import com.ridematching.auth.dto.RegisterDriverRequest;
import com.ridematching.auth.dto.RegisterRiderRequest;
import com.ridematching.common.exception.DuplicateResourceException;
import com.ridematching.driver.entity.DriverProfile;
import com.ridematching.driver.repository.DriverProfileRepository;
import com.ridematching.rider.entity.RiderProfile;
import com.ridematching.rider.repository.RiderProfileRepository;
import com.ridematching.user.entity.Role;
import com.ridematching.user.entity.User;
import com.ridematching.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final RiderProfileRepository riderProfileRepository;
    private final DriverProfileRepository driverProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final TokenService tokenService;

    public AuthService(
            UserRepository userRepository,
            RiderProfileRepository riderProfileRepository,
            DriverProfileRepository driverProfileRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            TokenService tokenService
    ) {
        this.userRepository = userRepository;
        this.riderProfileRepository = riderProfileRepository;
        this.driverProfileRepository = driverProfileRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.tokenService = tokenService;
    }

    @Transactional
    public AuthResponse registerRider(RegisterRiderRequest request) {
        validateSharedUserFields(request.email(), request.phoneNumber());

        User user = userRepository.save(new User(
                request.email().toLowerCase(),
                passwordEncoder.encode(request.password()),
                request.fullName(),
                request.phoneNumber(),
                Role.RIDER));
        riderProfileRepository.save(new RiderProfile(user));
        log.info("Registered rider account: userId={}", user.getId());

        return tokenResponse(user);
    }

    @Transactional
    public AuthResponse registerDriver(RegisterDriverRequest request) {
        validateSharedUserFields(request.email(), request.phoneNumber());
        if (driverProfileRepository.existsByLicenseNumber(request.licenseNumber())) {
            throw new DuplicateResourceException("License number is already registered");
        }
        if (driverProfileRepository.existsByVehicleNumber(request.vehicleNumber())) {
            throw new DuplicateResourceException("Vehicle number is already registered");
        }

        User user = userRepository.save(new User(
                request.email().toLowerCase(),
                passwordEncoder.encode(request.password()),
                request.fullName(),
                request.phoneNumber(),
                Role.DRIVER));
        driverProfileRepository.save(new DriverProfile(
                user,
                request.licenseNumber(),
                request.vehicleNumber(),
                request.vehicleModel()));
        log.info("Registered driver account: userId={}", user.getId());

        return tokenResponse(user);
    }

    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email().toLowerCase(), request.password()));

        User user = userRepository.findByEmail(request.email().toLowerCase())
                .orElseThrow(() -> new IllegalStateException("Authenticated user was not found"));
        return tokenResponse(user);
    }

    private void validateSharedUserFields(String email, String phoneNumber) {
        if (userRepository.existsByEmail(email.toLowerCase())) {
            throw new DuplicateResourceException("Email is already registered");
        }
        if (userRepository.existsByPhoneNumber(phoneNumber)) {
            throw new DuplicateResourceException("Phone number is already registered");
        }
    }

    private AuthResponse tokenResponse(User user) {
        String token = tokenService.generateToken(new AppUserDetails(user));
        return AuthResponse.bearer(token, user.getId(), user.getRole(), user.getFullName());
    }
}
