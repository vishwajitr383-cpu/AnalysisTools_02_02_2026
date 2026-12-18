package com.careerportal.app.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "work_experiences")
public class WorkExperience {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "profile_id", nullable = false)
    private CandidateProfile profile;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(nullable = false, length = 200)
    private String company;

    @Column(name = "employment_type", nullable = false, length = 40)
    private String employmentType;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "is_current_role", nullable = false)
    private boolean currentRole;

    @Column(columnDefinition = "text")
    private String responsibilities;

    @Column(columnDefinition = "text")
    private String deliverables;

    protected WorkExperience() {
    }

    public WorkExperience(
            String title,
            String company,
            String employmentType,
            LocalDate startDate,
            LocalDate endDate,
            boolean currentRole,
            String responsibilities,
            String deliverables
    ) {
        this.title = title;
        this.company = company;
        this.employmentType = employmentType;
        this.startDate = startDate;
        this.endDate = currentRole ? null : endDate;
        this.currentRole = currentRole;
        this.responsibilities = responsibilities;
        this.deliverables = deliverables;
    }

    public UUID getId() { return id; }
    public String getTitle() { return title; }
    public String getCompany() { return company; }
    public String getEmploymentType() { return employmentType; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public boolean isCurrentRole() { return currentRole; }
    public String getResponsibilities() { return responsibilities; }
    public String getDeliverables() { return deliverables; }
    public void setProfile(CandidateProfile profile) { this.profile = profile; }
}
