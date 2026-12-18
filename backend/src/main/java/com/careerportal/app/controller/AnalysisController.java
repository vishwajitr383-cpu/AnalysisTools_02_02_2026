package com.careerportal.app.controller;

import com.careerportal.app.dto.AnalysisRequest;
import com.careerportal.app.dto.AnalysisResponse;
import com.careerportal.app.service.AnalysisReportService;
import com.careerportal.app.service.ResumeAnalysisService;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping
@PreAuthorize("hasRole('CANDIDATE')")
public class AnalysisController {
    private final ResumeAnalysisService analyses;
    private final AnalysisReportService reports;

    public AnalysisController(
            ResumeAnalysisService analyses,
            AnalysisReportService reports
    ) {
        this.analyses = analyses;
        this.reports = reports;
    }

    @PostMapping("/resumes/{resumeId}/analyze")
    public AnalysisResponse analyze(
            Authentication authentication,
            @PathVariable UUID resumeId,
            @RequestBody(required = false) AnalysisRequest request
    ) {
        return analyses.analyze(
                userId(authentication),
                resumeId,
                request == null ? null : request.jobId()
        );
    }

    @GetMapping("/analyses")
    public List<AnalysisResponse> history(Authentication authentication) {
        return analyses.history(userId(authentication));
    }

    @GetMapping("/analyses/{analysisId}")
    public AnalysisResponse get(
            Authentication authentication,
            @PathVariable UUID analysisId
    ) {
        return analyses.get(userId(authentication), analysisId);
    }

    @GetMapping("/analyses/{analysisId}/report")
    public ResponseEntity<byte[]> report(
            Authentication authentication,
            @PathVariable UUID analysisId
    ) {
        AnalysisResponse analysis = analyses.get(userId(authentication), analysisId);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename("resume-analysis-" + analysisId + ".pdf", StandardCharsets.UTF_8)
                        .build()
                        .toString())
                .body(reports.createPdf(analysis));
    }

    private UUID userId(Authentication authentication) {
        return UUID.fromString(authentication.getName());
    }
}
