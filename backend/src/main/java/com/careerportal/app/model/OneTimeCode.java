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

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "one_time_codes")
public class OneTimeCode {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccount user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private OneTimeCodePurpose purpose;

    @Column(name = "code_hash", nullable = false, length = 64)
    private String codeHash;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "consumed_at")
    private Instant consumedAt;

    @Column(nullable = false)
    private int attempts;

    protected OneTimeCode() {
    }

    public OneTimeCode(
            UserAccount user,
            OneTimeCodePurpose purpose,
            String codeHash,
            Instant expiresAt
    ) {
        this.user = user;
        this.purpose = purpose;
        this.codeHash = codeHash;
        this.expiresAt = expiresAt;
    }

    public void invalidate() {
        if (consumedAt == null) consumedAt = Instant.now();
    }

    public void recordFailedAttempt() {
        attempts++;
        if (attempts >= 5) invalidate();
    }

    public boolean isValidAt(Instant now) {
        return consumedAt == null && expiresAt.isAfter(now) && attempts < 5;
    }

    public UserAccount getUser() { return user; }
    public OneTimeCodePurpose getPurpose() { return purpose; }
    public String getCodeHash() { return codeHash; }
    public Instant getCreatedAt() { return createdAt; }
}
