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
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "job_alert_deliveries", uniqueConstraints = @UniqueConstraint(
        name = "uq_job_alert_delivery",
        columnNames = {"alert_id", "job_id"}
))
public class JobAlertDelivery {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "alert_id", nullable = false)
    private JobAlert alert;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_id", nullable = false)
    private JobPosting job;

    @Column(name = "notified_at", nullable = false)
    private Instant notifiedAt = Instant.now();

    protected JobAlertDelivery() {
    }

    public JobAlertDelivery(JobAlert alert, JobPosting job) {
        this.alert = alert;
        this.job = job;
    }
}
