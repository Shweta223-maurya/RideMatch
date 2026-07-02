package com.ridematching.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ridematching.auth.dto.AuthResponse;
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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RiderProfileRepository riderProfileRepository;

    @Mock
    private DriverProfileRepository driverProfileRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthenticationManager authenticationManager;

    @Test
    void registerRiderCreatesUserProfileAndToken() {
        AuthService authService = authService();
        RegisterRiderRequest request = new RegisterRiderRequest(
                "Rider@Example.com",
                "password123",
                "Riya Rider",
                "9999999999");

        when(passwordEncoder.encode("password123")).thenReturn("hashed-password");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AuthResponse response = authService.registerRider(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        verify(riderProfileRepository).save(any(RiderProfile.class));

        User savedUser = userCaptor.getValue();
        assertThat(savedUser.getEmail()).isEqualTo("rider@example.com");
        assertThat(savedUser.getPasswordHash()).isEqualTo("hashed-password");
        assertThat(savedUser.getRole()).isEqualTo(Role.RIDER);
        assertThat(response.accessToken()).isEqualTo("jwt-token");
        assertThat(response.role()).isEqualTo(Role.RIDER);
    }

    @Test
    void registerDriverCreatesUserProfileAndToken() {
        AuthService authService = authService();
        RegisterDriverRequest request = new RegisterDriverRequest(
                "Driver@Example.com",
                "password123",
                "Dev Driver",
                "8888888888",
                "DL-12345",
                "KA01AB1234",
                "Honda City");

        when(passwordEncoder.encode("password123")).thenReturn("hashed-password");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AuthResponse response = authService.registerDriver(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        verify(driverProfileRepository).save(any(DriverProfile.class));

        User savedUser = userCaptor.getValue();
        assertThat(savedUser.getEmail()).isEqualTo("driver@example.com");
        assertThat(savedUser.getRole()).isEqualTo(Role.DRIVER);
        assertThat(response.accessToken()).isEqualTo("jwt-token");
        assertThat(response.role()).isEqualTo(Role.DRIVER);
    }

    @Test
    void registerRiderRejectsDuplicateEmail() {
        AuthService authService = authService();
        RegisterRiderRequest request = new RegisterRiderRequest(
                "rider@example.com",
                "password123",
                "Riya Rider",
                "9999999999");

        when(userRepository.existsByEmail("rider@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.registerRider(request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessage("Email is already registered");

        verify(userRepository, never()).save(any(User.class));
        verify(riderProfileRepository, never()).save(any(RiderProfile.class));
    }

    private AuthService authService() {
        return new AuthService(
                userRepository,
                riderProfileRepository,
                driverProfileRepository,
                passwordEncoder,
                authenticationManager,
                userDetails -> "jwt-token");
    }
}
