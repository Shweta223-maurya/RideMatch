package com.ridematching.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterDriverRequest(
        @NotBlank @Email String email,
        @NotBlank @Size(min = 8, max = 72) String password,
        @NotBlank @Size(max = 120) String fullName,
        @NotBlank @Size(min = 10, max = 20) String phoneNumber,
        @NotBlank @Size(max = 60) String licenseNumber,
        @NotBlank @Size(max = 30) String vehicleNumber,
        @Size(max = 80) String vehicleModel
) {
}
