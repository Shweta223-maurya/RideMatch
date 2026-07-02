package com.ridematching.auth.dto;

import com.ridematching.user.entity.Role;
import java.util.UUID;

public record AuthResponse(
        String accessToken,
        String tokenType,
        UUID userId,
        Role role,
        String fullName
) {
    public static AuthResponse bearer(String accessToken, UUID userId, Role role, String fullName) {
        return new AuthResponse(accessToken, "Bearer", userId, role, fullName);
    }
}
