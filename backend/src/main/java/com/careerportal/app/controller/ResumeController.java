package com.careerportal.app.controller;

import com.careerportal.app.dto.ResumeResponse;
import com.careerportal.app.service.ResumeService;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/resumes")
@PreAuthorize("hasRole('CANDIDATE')")
public class ResumeController {
    private final ResumeService resumes;

    public ResumeController(ResumeService resumes) {
        this.resumes = resumes;
    }

    @GetMapping
    public List<ResumeResponse> list(Authentication authentication) {
        return resumes.list(userId(authentication));
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResumeResponse upload(
            Authentication authentication,
            @RequestParam("file") @NotNull MultipartFile file
    ) {
        return resumes.upload(userId(authentication), file);
    }

    @PostMapping(value = "/{resumeId}/replace", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResumeResponse replace(
            Authentication authentication,
            @PathVariable UUID resumeId,
            @RequestParam("file") @NotNull MultipartFile file
    ) {
        return resumes.replace(userId(authentication), resumeId, file);
    }

    @PatchMapping("/{resumeId}/default")
    public ResumeResponse setDefault(
            Authentication authentication,
            @PathVariable UUID resumeId
    ) {
        return resumes.setDefault(userId(authentication), resumeId);
    }

    @GetMapping("/{resumeId}/download")
    public ResponseEntity<byte[]> download(
            Authentication authentication,
            @PathVariable UUID resumeId
    ) {
        ResumeService.DownloadedResume file = resumes.download(userId(authentication), resumeId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(file.fileName(), StandardCharsets.UTF_8)
                        .build()
                        .toString())
                .body(file.bytes());
    }

    @DeleteMapping("/{resumeId}")
    public ResponseEntity<Void> delete(
            Authentication authentication,
            @PathVariable UUID resumeId
    ) {
        resumes.delete(userId(authentication), resumeId);
        return ResponseEntity.noContent().build();
    }

    private UUID userId(Authentication authentication) {
        return UUID.fromString(authentication.getName());
    }
}
