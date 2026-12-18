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
@Table(name = "resumes", uniqueConstraints = @UniqueConstraint(
        name = "uq_resume_user_version",
        columnNames = {"user_id", "version_number"}
))
public class ResumeDocument {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccount user;

    @Column(name = "file_name", nullable = false, length = 255)
    private String fileName;

    @Column(name = "storage_key", nullable = false, length = 1000)
    private String storageKey;

    @Column(name = "content_type", nullable = false, length = 120)
    private String contentType;

    @Column(name = "file_size_bytes", nullable = false)
    private long fileSizeBytes;

    @Column(name = "version_number", nullable = false)
    private int versionNumber;

    @Column(name = "is_default", nullable = false)
    private boolean isDefault;

    @Column(name = "extracted_text", columnDefinition = "text")
    private String extractedText;

    @Column(name = "uploaded_at", nullable = false)
    private Instant uploadedAt = Instant.now();

    protected ResumeDocument() {
    }

    public ResumeDocument(
            UserAccount user,
            String fileName,
            String storageKey,
            String contentType,
            long fileSizeBytes,
            int versionNumber,
            boolean isDefault,
            String extractedText
    ) {
        this.user = user;
        this.fileName = fileName;
        this.storageKey = storageKey;
        this.contentType = contentType;
        this.fileSizeBytes = fileSizeBytes;
        this.versionNumber = versionNumber;
        this.isDefault = isDefault;
        this.extractedText = extractedText;
    }

    public void replaceFile(String fileName, String storageKey, String contentType, long fileSizeBytes) {
        this.fileName = fileName;
        this.storageKey = storageKey;
        this.contentType = contentType;
        this.fileSizeBytes = fileSizeBytes;
        this.uploadedAt = Instant.now();
    }

    public void setDefault(boolean isDefault) { this.isDefault = isDefault; }
    public UUID getId() { return id; }
    public UserAccount getUser() { return user; }
    public String getFileName() { return fileName; }
    public String getStorageKey() { return storageKey; }
    public String getContentType() { return contentType; }
    public long getFileSizeBytes() { return fileSizeBytes; }
    public int getVersionNumber() { return versionNumber; }
    public boolean isDefault() { return isDefault; }
    public Instant getUploadedAt() { return uploadedAt; }
    public String getExtractedText() { return extractedText; }
}
