package com.careerportal.app.controller;

import com.careerportal.app.dto.ApplicationHistoryResponse;
import com.careerportal.app.dto.ApplicationResponse;
import com.careerportal.app.dto.ApplicationStatusRequest;
import com.careerportal.app.service.JobService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/applications")
public class ApplicationController {
    private final JobService jobs;

    public ApplicationController(JobService jobs) {
        this.jobs = jobs;
    }

    @PatchMapping("/{applicationId}/status")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    public ApplicationResponse changeStatus(
            Authentication authentication,
            @PathVariable UUID applicationId,
            @Valid @RequestBody ApplicationStatusRequest request
    ) {
        return jobs.changeApplicationStatus(
                userId(authentication),
                isAdmin(authentication),
                applicationId,
                request
        );
    }

    @PostMapping("/{applicationId}/withdraw")
    @PreAuthorize("hasRole('CANDIDATE')")
    public ApplicationResponse withdraw(
            Authentication authentication,
            @PathVariable UUID applicationId
    ) {
        return jobs.withdraw(userId(authentication), applicationId);
    }

    @GetMapping("/{applicationId}/history")
    @PreAuthorize("hasAnyRole('CANDIDATE', 'RECRUITER', 'ADMIN')")
    public List<ApplicationHistoryResponse> history(
            Authentication authentication,
            @PathVariable UUID applicationId
    ) {
        return jobs.applicationHistory(
                userId(authentication),
                isAdmin(authentication),
                applicationId
        );
    }

    private UUID userId(Authentication authentication) {
        return UUID.fromString(authentication.getName());
    }

    private boolean isAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
    }
}
