package com.careerportal.app.model;

import jakarta.persistence.Column;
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
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "job_applications", uniqueConstraints = @UniqueConstraint(
        name = "uq_job_application_user_job",
        columnNames = {"user_id", "job_id"}
))
public class JobApplication {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccount user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_id", nullable = false)
    private JobPosting job;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resume_id")
    private ResumeDocument resume;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "analysis_id")
    private ResumeAnalysis analysis;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private ApplicationStatus status = ApplicationStatus.APPLIED;

    @Column(name = "applied_at", nullable = false)
    private Instant appliedAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @Column(name = "withdrawn_at")
    private Instant withdrawnAt;

    protected JobApplication() {
    }

    public JobApplication(
            UserAccount user,
            JobPosting job,
            ResumeDocument resume,
            ResumeAnalysis analysis
    ) {
        this.user = user;
        this.job = job;
        this.resume = resume;
        this.analysis = analysis;
    }

    public void updateStatus(ApplicationStatus status) {
        this.status = status;
        this.updatedAt = Instant.now();
        this.withdrawnAt = status == ApplicationStatus.WITHDRAWN ? Instant.now() : null;
    }

    public UUID getId() { return id; }
    public UserAccount getUser() { return user; }
    public JobPosting getJob() { return job; }
    public ResumeDocument getResume() { return resume; }
    public ResumeAnalysis getAnalysis() { return analysis; }
    public ApplicationStatus getStatus() { return status; }
    public Instant getAppliedAt() { return appliedAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Instant getWithdrawnAt() { return withdrawnAt; }
}
