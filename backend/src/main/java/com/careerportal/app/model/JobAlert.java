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

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "job_alerts")
public class JobAlert {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccount user;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(length = 500)
    private String keywords;

    @Column(length = 160)
    private String location;

    @Enumerated(EnumType.STRING)
    @Column(name = "work_mode", length = 20)
    private WorkMode workMode;

    @Column(name = "min_salary_lpa", precision = 10, scale = 2)
    private BigDecimal minSalaryLpa;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected JobAlert() {
    }

    public JobAlert(
            UserAccount user,
            String name,
            String keywords,
            String location,
            WorkMode workMode,
            BigDecimal minSalaryLpa
    ) {
        this.user = user;
        this.name = name;
        this.keywords = keywords;
        this.location = location;
        this.workMode = workMode;
        this.minSalaryLpa = minSalaryLpa;
    }

    public void setActive(boolean active) { this.active = active; }
    public UUID getId() { return id; }
    public UserAccount getUser() { return user; }
    public String getName() { return name; }
    public String getKeywords() { return keywords; }
    public String getLocation() { return location; }
    public WorkMode getWorkMode() { return workMode; }
    public BigDecimal getMinSalaryLpa() { return minSalaryLpa; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
}
