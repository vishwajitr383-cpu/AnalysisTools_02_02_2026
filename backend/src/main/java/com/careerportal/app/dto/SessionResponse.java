package com.careerportal.app.dto;

import com.careerportal.app.model.UserAccount;

import java.util.UUID;

public record SessionResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        UUID id,
        String fullName,
        String email,
        String role,
        boolean verified
) {
    public static SessionResponse from(
            String accessToken,
            String refreshToken,
            UserAccount user
    ) {
        return new SessionResponse(
                accessToken,
                refreshToken,
                "Bearer",
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole().name(),
                user.isVerified()
        );
    }
}
