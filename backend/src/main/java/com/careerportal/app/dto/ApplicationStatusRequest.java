package com.careerportal.app.dto;

import com.careerportal.app.model.ApplicationStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ApplicationStatusRequest(
        @NotNull ApplicationStatus status,
        @Size(max = 1000) String note
) {
}
