package com.careerportal.app.controller;

import com.careerportal.app.dto.ApplyRequest;
import com.careerportal.app.dto.ApplicantResponse;
import com.careerportal.app.dto.ApplicationResponse;
import com.careerportal.app.dto.JobRequest;
import com.careerportal.app.dto.JobResponse;
import com.careerportal.app.dto.JobStatusRequest;
import com.careerportal.app.service.JobService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

import static org.springframework.http.HttpStatus.UNAUTHORIZED;

@RestController
@RequestMapping("/jobs")
public class JobController {
    private final JobService jobs;

    public JobController(JobService jobs) {
        this.jobs = jobs;
    }

    @GetMapping
    public List<JobResponse> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) String skills,
            @RequestParam(required = false) String workMode,
            @RequestParam(required = false) String experienceLevel,
            Authentication authentication
    ) {
        return jobs.search(
                q,
                location,
                skills,
                workMode,
                experienceLevel,
                optionalUserId(authentication)
        );
    }

    @GetMapping("/recommended")
    @PreAuthorize("hasRole('CANDIDATE')")
    public List<JobResponse> recommendations(Authentication authentication) {
        return jobs.recommendations(userId(authentication));
    }

    @GetMapping("/trending")
    public List<JobResponse> trending(Authentication authentication) {
        return jobs.trendingJobs(optionalUserId(authentication));
    }

    @GetMapping("/saved")
    @PreAuthorize("hasRole('CANDIDATE')")
    public List<JobResponse> saved(Authentication authentication) {
        return jobs.saved(userId(authentication));
    }

    @GetMapping("/applied")
    @PreAuthorize("hasRole('CANDIDATE')")
    public List<ApplicationResponse> applied(Authentication authentication) {
        return jobs.applicationsFor(userId(authentication));
    }

    @GetMapping("/managed")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    public List<JobResponse> managed(Authentication authentication) {
        return jobs.managedJobs(userId(authentication));
    }

    @GetMapping("/{jobId}")
    public JobResponse get(@PathVariable UUID jobId, Authentication authentication) {
        return jobs.getPublicJob(jobId, optionalUserId(authentication));
    }

    @GetMapping("/{jobId}/similar")
    public List<JobResponse> similar(
            @PathVariable UUID jobId,
            Authentication authentication
    ) {
        return jobs.similarJobs(jobId, optionalUserId(authentication));
    }

    @GetMapping("/{jobId}/applications")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    public List<ApplicantResponse> applicants(
            Authentication authentication,
            @PathVariable UUID jobId
    ) {
        return jobs.applicants(userId(authentication), isAdmin(authentication), jobId);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    public JobResponse create(
            Authentication authentication,
            @Valid @RequestBody JobRequest request
    ) {
        return jobs.create(userId(authentication), request);
    }

    @PutMapping("/{jobId}")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    public JobResponse update(
            Authentication authentication,
            @PathVariable UUID jobId,
            @Valid @RequestBody JobRequest request
    ) {
        return jobs.update(
                userId(authentication),
                isAdmin(authentication),
                jobId,
                request
        );
    }

    @PatchMapping("/{jobId}/status")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    public JobResponse changeStatus(
            Authentication authentication,
            @PathVariable UUID jobId,
            @Valid @RequestBody JobStatusRequest request
    ) {
        return jobs.changeLifecycle(
                userId(authentication),
                isAdmin(authentication),
                jobId,
                request.status()
        );
    }

    @PostMapping("/{jobId}/save")
    @PreAuthorize("hasRole('CANDIDATE')")
    public JobResponse toggleSaved(
            Authentication authentication,
            @PathVariable UUID jobId
    ) {
        return jobs.toggleSaved(userId(authentication), jobId);
    }

    @PostMapping("/{jobId}/apply")
    @PreAuthorize("hasRole('CANDIDATE')")
    public ApplicationResponse apply(
            Authentication authentication,
            @PathVariable UUID jobId,
            @RequestBody(required = false) ApplyRequest request
    ) {
        return jobs.apply(
                userId(authentication),
                jobId,
                request == null ? null : request.resumeId(),
                request == null ? null : request.analysisId()
        );
    }

    private UUID optionalUserId(Authentication authentication) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getName())) {
            return null;
        }
        return userId(authentication);
    }

    private UUID userId(Authentication authentication) {
        if (authentication == null || "anonymousUser".equals(authentication.getName())) {
            throw new ResponseStatusException(UNAUTHORIZED, "Authentication required.");
        }
        return UUID.fromString(authentication.getName());
    }

    private boolean isAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
    }
}
