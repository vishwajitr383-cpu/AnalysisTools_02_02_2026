package com.careerportal.app.controller;

import com.careerportal.app.dto.AlertActiveRequest;
import com.careerportal.app.dto.JobAlertRequest;
import com.careerportal.app.dto.JobAlertResponse;
import com.careerportal.app.service.JobAlertService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/job-alerts")
@PreAuthorize("hasRole('CANDIDATE')")
public class JobAlertController {
    private final JobAlertService alerts;

    public JobAlertController(JobAlertService alerts) {
        this.alerts = alerts;
    }

    @GetMapping
    public List<JobAlertResponse> list(Authentication authentication) {
        return alerts.list(userId(authentication));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public JobAlertResponse create(
            Authentication authentication,
            @Valid @RequestBody JobAlertRequest request
    ) {
        return alerts.create(userId(authentication), request);
    }

    @PatchMapping("/{alertId}/active")
    public JobAlertResponse setActive(
            Authentication authentication,
            @PathVariable UUID alertId,
            @RequestBody AlertActiveRequest request
    ) {
        return alerts.setActive(userId(authentication), alertId, request.active());
    }

    @DeleteMapping("/{alertId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(Authentication authentication, @PathVariable UUID alertId) {
        alerts.delete(userId(authentication), alertId);
    }

    private UUID userId(Authentication authentication) {
        return UUID.fromString(authentication.getName());
    }
}
