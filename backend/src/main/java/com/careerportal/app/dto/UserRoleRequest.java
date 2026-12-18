package com.careerportal.app.dto;

import com.careerportal.app.model.UserRole;
import jakarta.validation.constraints.NotNull;

public record UserRoleRequest(@NotNull UserRole role) {
}
