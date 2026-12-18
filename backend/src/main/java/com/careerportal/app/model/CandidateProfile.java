package com.careerportal.app.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "candidate_profiles")
public class CandidateProfile {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private UserAccount user;

    @Column(length = 180)
    private String headline;

    @Column(columnDefinition = "text")
    private String summary;

    @Column(length = 120)
    private String city;

    @Column(name = "avatar_url", length = 1000)
    private String avatarUrl;

    @Column(name = "available_for_work", nullable = false)
    private boolean availableForWork = true;

    @Column(name = "phone_visible", nullable = false)
    private boolean phoneVisible;

    @Column(name = "email_visible", nullable = false)
    private boolean emailVisible;

    @Enumerated(EnumType.STRING)
    @Column(name = "work_mode", nullable = false, length = 20)
    private WorkMode workMode = WorkMode.ANY;

    @Column(name = "expected_min_lpa", precision = 10, scale = 2)
    private BigDecimal expectedMinLpa;

    @Column(name = "expected_max_lpa", precision = 10, scale = 2)
    private BigDecimal expectedMaxLpa;

    @Column(name = "notice_period_days")
    private Integer noticePeriodDays;

    @ElementCollection
    @CollectionTable(name = "profile_target_roles", joinColumns = @JoinColumn(name = "profile_id"))
    @Column(name = "role_name", nullable = false, length = 160)
    private List<String> targetRoles = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "profile_preferred_cities", joinColumns = @JoinColumn(name = "profile_id"))
    @Column(name = "city_name", nullable = false, length = 120)
    private List<String> preferredCities = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "profile_job_types", joinColumns = @JoinColumn(name = "profile_id"))
    @Column(name = "job_type", nullable = false, length = 40)
    private List<String> jobTypes = new ArrayList<>();

    @OneToMany(mappedBy = "profile", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("name ASC")
    private List<ProfileSkill> skills = new ArrayList<>();

    @OneToMany(mappedBy = "profile", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("graduationYear DESC")
    private List<EducationRecord> education = new ArrayList<>();

    @OneToMany(mappedBy = "profile", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("startDate DESC")
    private List<WorkExperience> experiences = new ArrayList<>();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected CandidateProfile() {
    }

    public CandidateProfile(UserAccount user) {
        this.user = user;
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UserAccount getUser() { return user; }
    public String getHeadline() { return headline; }
    public String getSummary() { return summary; }
    public String getCity() { return city; }
    public String getAvatarUrl() { return avatarUrl; }
    public boolean isAvailableForWork() { return availableForWork; }
    public boolean isPhoneVisible() { return phoneVisible; }
    public boolean isEmailVisible() { return emailVisible; }
    public WorkMode getWorkMode() { return workMode; }
    public BigDecimal getExpectedMinLpa() { return expectedMinLpa; }
    public BigDecimal getExpectedMaxLpa() { return expectedMaxLpa; }
    public Integer getNoticePeriodDays() { return noticePeriodDays; }
    public List<String> getTargetRoles() { return targetRoles; }
    public List<String> getPreferredCities() { return preferredCities; }
    public List<String> getJobTypes() { return jobTypes; }
    public List<ProfileSkill> getSkills() { return skills; }
    public List<EducationRecord> getEducation() { return education; }
    public List<WorkExperience> getExperiences() { return experiences; }

    public void update(
            String fullName,
            String phone,
            String headline,
            String summary,
            String city,
            String avatarUrl,
            boolean availableForWork,
            boolean phoneVisible,
            boolean emailVisible,
            WorkMode workMode,
            BigDecimal expectedMinLpa,
            BigDecimal expectedMaxLpa,
            Integer noticePeriodDays,
            List<String> targetRoles,
            List<String> preferredCities,
            List<String> jobTypes
    ) {
        user.updateProfile(fullName, phone);
        this.headline = headline;
        this.summary = summary;
        this.city = city;
        this.avatarUrl = avatarUrl;
        this.availableForWork = availableForWork;
        this.phoneVisible = phoneVisible;
        this.emailVisible = emailVisible;
        this.workMode = workMode;
        this.expectedMinLpa = expectedMinLpa;
        this.expectedMaxLpa = expectedMaxLpa;
        this.noticePeriodDays = noticePeriodDays;
        this.targetRoles = new ArrayList<>(targetRoles);
        this.preferredCities = new ArrayList<>(preferredCities);
        this.jobTypes = new ArrayList<>(jobTypes);
        this.updatedAt = Instant.now();
    }

    public void replaceSkills(List<ProfileSkill> values) {
        skills.clear();
        values.forEach(skill -> {
            skill.setProfile(this);
            skills.add(skill);
        });
        this.updatedAt = Instant.now();
    }

    public void replaceEducation(List<EducationRecord> values) {
        education.clear();
        values.forEach(item -> {
            item.setProfile(this);
            education.add(item);
        });
        this.updatedAt = Instant.now();
    }

    public void replaceExperiences(List<WorkExperience> values) {
        experiences.clear();
        values.forEach(item -> {
            item.setProfile(this);
            experiences.add(item);
        });
        this.updatedAt = Instant.now();
    }
}
