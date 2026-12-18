package com.careerportal.app.dto;

import com.careerportal.app.model.ResumeDocument;

import java.time.Instant;
import java.util.UUID;

public record ResumeResponse(
        UUID id,
        String fileName,
        String contentType,
        long fileSizeBytes,
        int versionNumber,
        boolean isDefault,
        Instant uploadedAt
) {
    public static ResumeResponse from(ResumeDocument resume) {
        return new ResumeResponse(
                resume.getId(),
                resume.getFileName(),
                resume.getContentType(),
                resume.getFileSizeBytes(),
                resume.getVersionNumber(),
                resume.isDefault(),
                resume.getUploadedAt()
        );
    }
}
