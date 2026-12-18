package com.careerportal.app.dto;

import com.careerportal.app.model.JobAlert;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record JobAlertResponse(
        UUID id,
        String name,
        String keywords,
        String location,
        String workMode,
        BigDecimal minSalaryLpa,
        boolean active,
        Instant createdAt
) {
    public static JobAlertResponse from(JobAlert alert) {
        return new JobAlertResponse(
                alert.getId(),
                alert.getName(),
                alert.getKeywords(),
                alert.getLocation(),
                alert.getWorkMode() == null ? null : alert.getWorkMode().name(),
                alert.getMinSalaryLpa(),
                alert.isActive(),
                alert.getCreatedAt()
        );
    }
}
