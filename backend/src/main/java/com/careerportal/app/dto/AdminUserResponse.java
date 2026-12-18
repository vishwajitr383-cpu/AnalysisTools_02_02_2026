package com.careerportal.app.dto;

import com.careerportal.app.model.UserAccount;

import java.time.Instant;
import java.util.UUID;

public record AdminUserResponse(
        UUID id,
        String fullName,
        String email,
        String phone,
        String role,
        boolean enabled,
        boolean verified,
        Instant createdAt
) {
    public static AdminUserResponse from(UserAccount user) {
        return new AdminUserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole().name(),
                user.isEnabled(),
                user.isVerified(),
                user.getCreatedAt()
        );
    }
}
