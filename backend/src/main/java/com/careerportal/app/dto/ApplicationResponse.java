package com.careerportal.app.dto;

import com.careerportal.app.model.JobApplication;

import java.time.Instant;
import java.util.UUID;

public record ApplicationResponse(
        UUID id,
        String status,
        Instant appliedAt,
        Instant updatedAt,
        UUID resumeId,
        UUID analysisId,
        JobResponse job
) {
    public static ApplicationResponse from(
            JobApplication application,
            JobResponse jobResponse
    ) {
        return new ApplicationResponse(
                application.getId(),
                application.getStatus().name(),
                application.getAppliedAt(),
                application.getUpdatedAt(),
                application.getResume() == null ? null : application.getResume().getId(),
                application.getAnalysis() == null ? null : application.getAnalysis().getId(),
                jobResponse
        );
    }
}
