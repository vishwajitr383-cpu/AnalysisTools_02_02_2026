package com.careerportal.app.dto;

import com.careerportal.app.model.WorkMode;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record JobRequest(
        @NotBlank @Size(max = 180) String title,
        @NotBlank @Size(max = 200) String companyName,
        @Size(max = 120) String industry,
        @Size(max = 160) String headquarters,
        @NotBlank @Size(max = 160) String location,
        @NotNull WorkMode workMode,
        @NotBlank @Size(max = 40) String employmentType,
        @Size(max = 60) String experienceLevel,
        @DecimalMin("0.0") BigDecimal salaryMinLpa,
        @DecimalMin("0.0") BigDecimal salaryMaxLpa,
        @NotBlank @Size(max = 20000) String description,
        @Size(max = 12000) String qualifications,
        LocalDate expiresAt,
        List<@NotBlank @Size(max = 100) String> requiredSkills,
        boolean publish
) {
}
