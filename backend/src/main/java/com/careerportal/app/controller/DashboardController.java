package com.careerportal.app.controller;

import com.careerportal.app.dto.DashboardStatsResponse;
import com.careerportal.app.service.DashboardService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/dashboard")
@PreAuthorize("hasRole('CANDIDATE')")
public class DashboardController {
    private final DashboardService dashboard;

    public DashboardController(DashboardService dashboard) {
        this.dashboard = dashboard;
    }

    @GetMapping("/stats")
    public DashboardStatsResponse stats(Authentication authentication) {
        return dashboard.candidateStats(UUID.fromString(authentication.getName()));
    }
}
