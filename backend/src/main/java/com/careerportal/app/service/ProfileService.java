package com.careerportal.app.service;

import com.careerportal.app.dto.ProfileRequest;
import com.careerportal.app.dto.ProfileResponse;
import com.careerportal.app.model.CandidateProfile;
import com.careerportal.app.model.EducationRecord;
import com.careerportal.app.model.ProfileSkill;
import com.careerportal.app.model.SkillProficiency;
import com.careerportal.app.model.UserAccount;
import com.careerportal.app.model.WorkExperience;
import com.careerportal.app.model.WorkMode;
import com.careerportal.app.repository.CandidateProfileRepository;
import com.careerportal.app.repository.UserAccountRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class ProfileService {
    private final CandidateProfileRepository profiles;
    private final UserAccountRepository users;

    public ProfileService(CandidateProfileRepository profiles, UserAccountRepository users) {
        this.profiles = profiles;
        this.users = users;
    }

    @Transactional
    public ProfileResponse get(UUID userId) {
        return ProfileResponse.from(getOrCreate(userId));
    }

    @Transactional
    public ProfileResponse update(UUID userId, ProfileRequest request) {
        CandidateProfile profile = getOrCreate(userId);
        if (request.email() != null
                && !request.email().isBlank()
                && !request.email().trim().equalsIgnoreCase(profile.getUser().getEmail())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Email address cannot be changed through profile updates."
            );
        }
        if (request.expectedMinLpa() != null
                && request.expectedMaxLpa() != null
                && request.expectedMinLpa().compareTo(request.expectedMaxLpa()) > 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Minimum salary cannot exceed maximum salary."
            );
        }

        profile.update(
                request.fullName().trim(),
                normalizeNullable(request.phone()),
                normalizeNullable(request.headline()),
                normalizeNullable(request.summary()),
                normalizeNullable(request.city()),
                normalizeNullable(request.avatarUrl()),
                request.availableForWork() == null || request.availableForWork(),
                Boolean.TRUE.equals(request.phoneVisible()),
                Boolean.TRUE.equals(request.emailVisible()),
                request.workMode() == null ? WorkMode.ANY : request.workMode(),
                request.expectedMinLpa(),
                request.expectedMaxLpa(),
                request.noticePeriodDays(),
                normalizeList(request.targetRoles()),
                normalizeList(request.preferredCities()),
                normalizeList(request.jobTypes())
        );

        profile.replaceSkills(request.skills() == null ? List.of() : request.skills().stream()
                .map(skill -> new ProfileSkill(
                        skill.name().trim(),
                        skill.proficiency() == null ? SkillProficiency.INTERMEDIATE : skill.proficiency(),
                        Boolean.TRUE.equals(skill.primary())
                ))
                .toList());
        profile.replaceEducation(request.education() == null ? List.of() : request.education().stream()
                .map(item -> new EducationRecord(
                        item.degree().trim(),
                        item.university().trim(),
                        normalizeNullable(item.fieldOfStudy()),
                        item.startYear(),
                        item.graduationYear(),
                        normalizeNullable(item.score()),
                        normalizeNullable(item.achievement())
                ))
                .toList());
        profile.replaceExperiences(request.experiences() == null ? List.of() : request.experiences().stream()
                .map(item -> new WorkExperience(
                        item.title().trim(),
                        item.company().trim(),
                        item.employmentType().trim().toUpperCase(Locale.ROOT),
                        item.startDate(),
                        item.endDate(),
                        Boolean.TRUE.equals(item.currentRole()),
                        normalizeNullable(item.responsibilities()),
                        normalizeNullable(item.deliverables())
                ))
                .toList());
        return ProfileResponse.from(profile);
    }

    private CandidateProfile getOrCreate(UUID userId) {
        return profiles.findByUserId(userId).orElseGet(() -> {
            UserAccount user = users.findById(userId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
            return profiles.save(new CandidateProfile(user));
        });
    }

    private List<String> normalizeList(List<String> values) {
        if (values == null) {
            return List.of();
        }
        return values.stream()
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .distinct()
                .toList();
    }

    private String normalizeNullable(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
