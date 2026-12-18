package com.careerportal.app.service;

import com.careerportal.app.dto.ResumeResponse;
import com.careerportal.app.model.ApplicationStatus;
import com.careerportal.app.model.ResumeDocument;
import com.careerportal.app.model.UserAccount;
import com.careerportal.app.repository.JobApplicationRepository;
import com.careerportal.app.repository.ResumeDocumentRepository;
import com.careerportal.app.repository.UserAccountRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

@Service
public class ResumeService {
    private static final long MAX_SIZE_BYTES = 5L * 1024 * 1024;
    private static final List<ApplicationStatus> ACTIVE_APPLICATION_STATUSES = List.of(
            ApplicationStatus.APPLIED,
            ApplicationStatus.UNDER_REVIEW,
            ApplicationStatus.SHORTLISTED
    );

    private final ResumeDocumentRepository resumes;
    private final UserAccountRepository users;
    private final JobApplicationRepository applications;
    private final ResumeFileStorage storage;
    private final ResumeTextExtractor textExtractor;

    public ResumeService(
            ResumeDocumentRepository resumes,
            UserAccountRepository users,
            JobApplicationRepository applications,
            ResumeFileStorage storage,
            ResumeTextExtractor textExtractor
    ) {
        this.resumes = resumes;
        this.users = users;
        this.applications = applications;
        this.storage = storage;
        this.textExtractor = textExtractor;
    }

    @Transactional(readOnly = true)
    public List<ResumeResponse> list(UUID userId) {
        return resumes.findAllByUserIdOrderByUploadedAtDesc(userId)
                .stream()
                .map(ResumeResponse::from)
                .toList();
    }

    @Transactional
    public ResumeResponse upload(UUID userId, MultipartFile file) {
        ValidatedFile validated = validate(file);
        UserAccount user = requireUser(userId);
        List<ResumeDocument> current = resumes.findAllByUserIdOrderByUploadedAtDesc(userId);
        int nextVersion = resumes.findFirstByUserIdOrderByVersionNumberDesc(userId)
                .map(resume -> resume.getVersionNumber() + 1)
                .orElse(1);
        boolean makeDefault = current.stream().noneMatch(ResumeDocument::isDefault);
        if (makeDefault) {
            current.forEach(resume -> resume.setDefault(false));
        }
        String storageKey = storage.store(validated.bytes(), validated.extension());
        try {
            String extractedText = textExtractor.extract(validated.bytes(), validated.contentType());
            ResumeDocument resume = resumes.save(new ResumeDocument(
                    user,
                    validated.fileName(),
                    storageKey,
                    validated.contentType(),
                    validated.bytes().length,
                    nextVersion,
                    makeDefault,
                    extractedText
            ));
            return ResumeResponse.from(resume);
        } catch (RuntimeException exception) {
            storage.delete(storageKey);
            throw exception;
        }
    }

    @Transactional
    public ResumeResponse replace(UUID userId, UUID resumeId, MultipartFile file) {
        ResumeDocument existing = resumes.findByIdAndUserId(resumeId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Resume not found."));
        if (existing.isDefault()) {
            existing.setDefault(false);
        }
        return upload(userId, file);
    }

    @Transactional
    public ResumeResponse setDefault(UUID userId, UUID resumeId) {
        ResumeDocument target = resumes.findByIdAndUserId(resumeId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Resume not found."));
        resumes.findAllByUserIdOrderByUploadedAtDesc(userId)
                .forEach(resume -> resume.setDefault(resume.getId().equals(target.getId())));
        return ResumeResponse.from(target);
    }

    @Transactional
    public void delete(UUID userId, UUID resumeId) {
        ResumeDocument resume = resumes.findByIdAndUserId(resumeId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Resume not found."));
        if (applications.existsByResumeIdAndStatusIn(resumeId, ACTIVE_APPLICATION_STATUSES)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This resume is linked to an active application and cannot be deleted."
            );
        }
        String storageKey = resume.getStorageKey();
        resumes.delete(resume);
        storage.delete(storageKey);

        if (resume.isDefault()) {
            resumes.findFirstByUserIdOrderByVersionNumberDesc(userId)
                    .ifPresent(value -> value.setDefault(true));
        }
    }

    @Transactional(readOnly = true)
    public DownloadedResume download(UUID userId, UUID resumeId) {
        ResumeDocument resume = resumes.findByIdAndUserId(resumeId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Resume not found."));
        return new DownloadedResume(
                resume.getFileName(),
                resume.getContentType(),
                storage.read(resume.getStorageKey())
        );
    }

    private ValidatedFile validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a resume file to upload.");
        }
        if (file.getSize() > MAX_SIZE_BYTES) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Resume files must be 5 MB or smaller.");
        }
        String originalName = file.getOriginalFilename();
        if (originalName == null || originalName.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Resume filename is required.");
        }
        String fileName = java.nio.file.Path.of(originalName)
                .getFileName()
                .toString()
                .replaceAll("[\\p{Cntrl}]", "")
                .trim();
        String lowerName = fileName.toLowerCase(Locale.ROOT);
        final String extension;
        final String contentType;
        if (lowerName.endsWith(".pdf")) {
            extension = ".pdf";
            contentType = "application/pdf";
        } else if (lowerName.endsWith(".docx")) {
            extension = ".docx";
            contentType = "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
        } else {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only PDF and DOCX resumes are supported.");
        }
        final byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Resume file could not be read.", exception);
        }
        if (bytes.length == 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Resume file is empty.");
        }
        if (extension.equals(".pdf")) {
            String signature = new String(bytes, 0, Math.min(bytes.length, 5), StandardCharsets.US_ASCII);
            if (!signature.startsWith("%PDF-")) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The selected file is not a valid PDF.");
            }
        } else if (!isDocx(bytes)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The selected file is not a valid DOCX document.");
        }
        return new ValidatedFile(fileName, extension, contentType, bytes);
    }

    private boolean isDocx(byte[] bytes) {
        if (bytes.length < 4 || bytes[0] != 'P' || bytes[1] != 'K') {
            return false;
        }
        boolean contentTypes = false;
        boolean documentXml = false;
        try (ZipInputStream zip = new ZipInputStream(new java.io.ByteArrayInputStream(bytes))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                contentTypes |= "[Content_Types].xml".equals(entry.getName());
                documentXml |= "word/document.xml".equals(entry.getName());
                if (contentTypes && documentXml) return true;
            }
            return false;
        } catch (IOException exception) {
            return false;
        }
    }

    private UserAccount requireUser(UUID userId) {
        return users.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found."));
    }

    private record ValidatedFile(
            String fileName,
            String extension,
            String contentType,
            byte[] bytes
    ) {
    }

    public record DownloadedResume(String fileName, String contentType, byte[] bytes) {
    }
}
