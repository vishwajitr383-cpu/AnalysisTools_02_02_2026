package com.careerportal.app.dto;

import com.careerportal.app.model.CandidateProfile;
import com.careerportal.app.model.EducationRecord;
import com.careerportal.app.model.ProfileSkill;
import com.careerportal.app.model.WorkExperience;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record ProfileResponse(
        UUID id,
        String fullName,
        String email,
        String phone,
        String headline,
        String summary,
        String city,
        String avatarUrl,
        boolean availableForWork,
        boolean phoneVisible,
        boolean emailVisible,
        String workMode,
        BigDecimal expectedMinLpa,
        BigDecimal expectedMaxLpa,
        Integer noticePeriodDays,
        List<String> targetRoles,
        List<String> preferredCities,
        List<String> jobTypes,
        List<SkillView> skills,
        List<EducationView> education,
        List<ExperienceView> experiences,
        int completenessPercent,
        List<String> incompleteSections
) {
    public record SkillView(UUID id, String name, String proficiency, boolean primary) {
        static SkillView from(ProfileSkill skill) {
            return new SkillView(
                    skill.getId(),
                    skill.getName(),
                    skill.getProficiency().name(),
                    skill.isPrimarySkill()
            );
        }
    }

    public record EducationView(
            UUID id,
            String degree,
            String university,
            String fieldOfStudy,
            Integer startYear,
            Integer graduationYear,
            String score,
            String achievement
    ) {
        static EducationView from(EducationRecord education) {
            return new EducationView(
                    education.getId(),
                    education.getDegree(),
                    education.getUniversity(),
                    education.getFieldOfStudy(),
                    education.getStartYear(),
                    education.getGraduationYear(),
                    education.getScore(),
                    education.getAchievement()
            );
        }
    }

    public record ExperienceView(
            UUID id,
            String title,
            String company,
            String employmentType,
            LocalDate startDate,
            LocalDate endDate,
            boolean currentRole,
            String responsibilities,
            String deliverables
    ) {
        static ExperienceView from(WorkExperience experience) {
            return new ExperienceView(
                    experience.getId(),
                    experience.getTitle(),
                    experience.getCompany(),
                    experience.getEmploymentType(),
                    experience.getStartDate(),
                    experience.getEndDate(),
                    experience.isCurrentRole(),
                    experience.getResponsibilities(),
                    experience.getDeliverables()
            );
        }
    }

    public static ProfileResponse from(CandidateProfile profile) {
        List<String> incomplete = new java.util.ArrayList<>();
        if (profile.getUser().getFullName().isBlank()
                || profile.getUser().getEmail().isBlank()
                || profile.getCity() == null
                || profile.getCity().isBlank()) {
            incomplete.add("personalDetails");
        }
        if (profile.getEducation().isEmpty()) {
            incomplete.add("education");
        }
        if (profile.getSkills().isEmpty()) {
            incomplete.add("skills");
        }
        int completeness = (3 - incomplete.size()) * 100 / 3;

        return new ProfileResponse(
                profile.getId(),
                profile.getUser().getFullName(),
                profile.getUser().getEmail(),
                profile.getUser().getPhone(),
                profile.getHeadline(),
                profile.getSummary(),
                profile.getCity(),
                profile.getAvatarUrl(),
                profile.isAvailableForWork(),
                profile.isPhoneVisible(),
                profile.isEmailVisible(),
                profile.getWorkMode().name(),
                profile.getExpectedMinLpa(),
                profile.getExpectedMaxLpa(),
                profile.getNoticePeriodDays(),
                List.copyOf(profile.getTargetRoles()),
                List.copyOf(profile.getPreferredCities()),
                List.copyOf(profile.getJobTypes()),
                profile.getSkills().stream().map(SkillView::from).toList(),
                profile.getEducation().stream().map(EducationView::from).toList(),
                profile.getExperiences().stream().map(ExperienceView::from).toList(),
                completeness,
                List.copyOf(incomplete)
        );
    }
}
