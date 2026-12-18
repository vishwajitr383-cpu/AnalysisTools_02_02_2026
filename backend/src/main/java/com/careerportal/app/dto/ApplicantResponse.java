package com.careerportal.app.dto;

import com.careerportal.app.model.JobApplication;

import java.time.Instant;
import java.util.UUID;

public record ApplicantResponse(
        UUID id,
        String candidateName,
        String email,
        String phone,
        String status,
        Instant appliedAt,
        UUID resumeId,
        UUID analysisId
) {
}
