package com.careerportal.app.model;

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
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "jobs")
public class JobPosting {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recruiter_id", nullable = false)
    private UserAccount recruiter;

    @Column(nullable = false, length = 180)
    private String title;

    @Column(name = "company_name", nullable = false, length = 200)
    private String companyName;

    @Column(length = 120)
    private String industry;

    @Column(length = 160)
    private String headquarters;

    @Column(nullable = false, length = 160)
    private String location;

    @Enumerated(EnumType.STRING)
    @Column(name = "work_mode", nullable = false, length = 20)
    private WorkMode workMode;

    @Column(name = "employment_type", nullable = false, length = 40)
    private String employmentType;

    @Column(name = "experience_level", length = 60)
    private String experienceLevel;

    @Column(name = "salary_min_lpa", precision = 10, scale = 2)
    private BigDecimal salaryMinLpa;

    @Column(name = "salary_max_lpa", precision = 10, scale = 2)
    private BigDecimal salaryMaxLpa;

    @Column(nullable = false, columnDefinition = "text")
    private String description;

    @Column(columnDefinition = "text")
    private String qualifications;

    @Column(name = "posting_date", nullable = false)
    private Instant postingDate;

    @Column(name = "expires_at")
    private LocalDate expiresAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private JobStatus status;

    @ElementCollection
    @CollectionTable(name = "job_required_skills", joinColumns = @JoinColumn(name = "job_id"))
    @Column(name = "skill_name", nullable = false, length = 100)
    private List<String> requiredSkills = new ArrayList<>();

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected JobPosting() {
    }

    public JobPosting(
            UserAccount recruiter,
            String title,
            String companyName,
            String industry,
            String headquarters,
            String location,
            WorkMode workMode,
            String employmentType,
            String experienceLevel,
            BigDecimal salaryMinLpa,
            BigDecimal salaryMaxLpa,
            String description,
            String qualifications,
            LocalDate expiresAt,
            List<String> requiredSkills
    ) {
        this.recruiter = recruiter;
        this.createdAt = Instant.now();
        this.update(title, companyName, industry, headquarters, location, workMode,
                employmentType, experienceLevel, salaryMinLpa, salaryMaxLpa,
                description, qualifications, expiresAt, requiredSkills);
        this.status = JobStatus.DRAFT;
        this.postingDate = this.createdAt;
    }

    public void update(
            String title,
            String companyName,
            String industry,
            String headquarters,
            String location,
            WorkMode workMode,
            String employmentType,
            String experienceLevel,
            BigDecimal salaryMinLpa,
            BigDecimal salaryMaxLpa,
            String description,
            String qualifications,
            LocalDate expiresAt,
            List<String> requiredSkills
    ) {
        this.title = title;
        this.companyName = companyName;
        this.industry = industry;
        this.headquarters = headquarters;
        this.location = location;
        this.workMode = workMode;
        this.employmentType = employmentType;
        this.experienceLevel = experienceLevel;
        this.salaryMinLpa = salaryMinLpa;
        this.salaryMaxLpa = salaryMaxLpa;
        this.description = description;
        this.qualifications = qualifications;
        this.expiresAt = expiresAt;
        this.requiredSkills = new ArrayList<>(requiredSkills);
        this.updatedAt = Instant.now();
    }

    public void setStatus(JobStatus status) {
        this.status = status;
        if (status == JobStatus.PUBLISHED && this.postingDate == null) {
            this.postingDate = Instant.now();
        }
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UserAccount getRecruiter() { return recruiter; }
    public String getTitle() { return title; }
    public String getCompanyName() { return companyName; }
    public String getIndustry() { return industry; }
    public String getHeadquarters() { return headquarters; }
    public String getLocation() { return location; }
    public WorkMode getWorkMode() { return workMode; }
    public String getEmploymentType() { return employmentType; }
    public String getExperienceLevel() { return experienceLevel; }
    public BigDecimal getSalaryMinLpa() { return salaryMinLpa; }
    public BigDecimal getSalaryMaxLpa() { return salaryMaxLpa; }
    public String getDescription() { return description; }
    public String getQualifications() { return qualifications; }
    public Instant getPostingDate() { return postingDate; }
    public LocalDate getExpiresAt() { return expiresAt; }
    public JobStatus getStatus() { return status; }
    public List<String> getRequiredSkills() { return requiredSkills; }
}
