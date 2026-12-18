package com.careerportal.app.dto;

import com.careerportal.app.model.SkillProficiency;
import com.careerportal.app.model.WorkMode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ProfileRequest(
        @NotBlank @Size(max = 160) String fullName,
        @Email @Size(max = 320) String email,
        @Size(max = 40) String phone,
        @Size(max = 180) String headline,
        @Size(max = 10000) String summary,
        @Size(max = 120) String city,
        @Size(max = 1000) String avatarUrl,
        Boolean availableForWork,
        Boolean phoneVisible,
        Boolean emailVisible,
        WorkMode workMode,
        @DecimalMin("0.0") BigDecimal expectedMinLpa,
        @DecimalMin("0.0") BigDecimal expectedMaxLpa,
        @PositiveOrZero Integer noticePeriodDays,
        List<@NotBlank @Size(max = 160) String> targetRoles,
        List<@NotBlank @Size(max = 120) String> preferredCities,
        List<@NotBlank @Size(max = 40) String> jobTypes,
        @Valid List<@Valid SkillInput> skills,
        @Valid List<@Valid EducationInput> education,
        @Valid List<@Valid ExperienceInput> experiences
) {
    public record SkillInput(
            @NotBlank @Size(max = 100) String name,
            SkillProficiency proficiency,
            Boolean primary
    ) {
    }

    public record EducationInput(
            @NotBlank @Size(max = 160) String degree,
            @NotBlank @Size(max = 200) String university,
            @Size(max = 160) String fieldOfStudy,
            Integer startYear,
            Integer graduationYear,
            @Size(max = 40) String score,
            @Size(max = 4000) String achievement
    ) {
    }

    public record ExperienceInput(
            @NotBlank @Size(max = 160) String title,
            @NotBlank @Size(max = 200) String company,
            @NotBlank @Size(max = 40) String employmentType,
            LocalDate startDate,
            LocalDate endDate,
            Boolean currentRole,
            @Size(max = 5000) String responsibilities,
            @Size(max = 5000) String deliverables
    ) {
    }
}
