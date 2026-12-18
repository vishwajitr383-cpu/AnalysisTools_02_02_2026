package com.careerportal.app.dto;

import com.careerportal.app.model.JobPosting;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record JobResponse(
        UUID id,
        String title,
        String companyName,
        String industry,
        String headquarters,
        String location,
        String workMode,
        String employmentType,
        String experienceLevel,
        BigDecimal salaryMinLpa,
        BigDecimal salaryMaxLpa,
        String description,
        String qualifications,
        List<String> requiredSkills,
        Instant postingDate,
        LocalDate expiresAt,
        String status,
        double matchPercentage,
        boolean isSaved,
        boolean isApplied
) {
    public static JobResponse from(
            JobPosting job,
            double matchPercentage,
            boolean isSaved,
            boolean isApplied
    ) {
        return new JobResponse(
                job.getId(),
                job.getTitle(),
                job.getCompanyName(),
                job.getIndustry(),
                job.getHeadquarters(),
                job.getLocation(),
                job.getWorkMode().name(),
                job.getEmploymentType(),
                job.getExperienceLevel(),
                job.getSalaryMinLpa(),
                job.getSalaryMaxLpa(),
                job.getDescription(),
                job.getQualifications(),
                List.copyOf(job.getRequiredSkills()),
                job.getPostingDate(),
                job.getExpiresAt(),
                job.getStatus().name(),
                matchPercentage,
                isSaved,
                isApplied
        );
    }
}
