package com.careerportal.app.model;

import jakarta.persistence.Entity;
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
@Table(name = "saved_jobs", uniqueConstraints = @UniqueConstraint(
        name = "uq_saved_job_user_job",
        columnNames = {"user_id", "job_id"}
))
public class SavedJob {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccount user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_id", nullable = false)
    private JobPosting job;

    @jakarta.persistence.Column(name = "saved_at", nullable = false)
    private Instant savedAt = Instant.now();

    protected SavedJob() {
    }

    public SavedJob(UserAccount user, JobPosting job) {
        this.user = user;
        this.job = job;
    }

    public UUID getId() { return id; }
    public UserAccount getUser() { return user; }
    public JobPosting getJob() { return job; }
    public Instant getSavedAt() { return savedAt; }
}
