package com.careerportal.app.controller;

import com.careerportal.app.dto.AdminAnalyticsResponse;
import com.careerportal.app.dto.AdminUserResponse;
import com.careerportal.app.dto.JobResponse;
import com.careerportal.app.dto.JobStatusRequest;
import com.careerportal.app.dto.UserRoleRequest;
import com.careerportal.app.dto.UserStatusRequest;
import com.careerportal.app.model.UserAccount;
import com.careerportal.app.repository.UserAccountRepository;
import com.careerportal.app.service.DashboardService;
import com.careerportal.app.service.JobService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;
import jakarta.validation.Valid;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
@Transactional
public class AdminController {
    private final UserAccountRepository users;
    private final DashboardService dashboard;
    private final JobService jobs;

    public AdminController(
            UserAccountRepository users,
            DashboardService dashboard,
            JobService jobs
    ) {
        this.users = users;
        this.dashboard = dashboard;
        this.jobs = jobs;
    }

    @GetMapping("/analytics")
    public AdminAnalyticsResponse analytics() {
        return dashboard.adminStats();
    }

    @GetMapping("/users")
    public List<AdminUserResponse> users(@RequestParam(required = false) String query) {
        List<UserAccount> result = query == null || query.isBlank()
                ? users.findAll()
                : users.findAllByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCase(
                        query.trim(),
                        query.trim()
                );
        return result.stream().map(AdminUserResponse::from).toList();
    }

    @GetMapping("/users/{userId}")
    public AdminUserResponse user(@PathVariable UUID userId) {
        return AdminUserResponse.from(findUser(userId));
    }

    @PatchMapping("/users/{userId}/status")
    public AdminUserResponse setUserStatus(
            Authentication authentication,
            @PathVariable UUID userId,
            @RequestBody UserStatusRequest request
    ) {
        if (!request.enabled() && userId.toString().equals(authentication.getName())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You cannot suspend your own admin account.");
        }
        UserAccount user = findUser(userId);
        user.setEnabled(request.enabled());
        return AdminUserResponse.from(user);
    }

    @PatchMapping("/users/{userId}/role")
    public AdminUserResponse setUserRole(
            Authentication authentication,
            @PathVariable UUID userId,
            @Valid @RequestBody UserRoleRequest request
    ) {
        if (userId.toString().equals(authentication.getName())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You cannot change your own account role.");
        }
        UserAccount user = findUser(userId);
        user.setRole(request.role());
        return AdminUserResponse.from(user);
    }

    @PatchMapping("/jobs/{jobId}/moderation")
    public JobResponse moderateJob(
            Authentication authentication,
            @PathVariable UUID jobId,
            @Valid @RequestBody JobStatusRequest request
    ) {
        return jobs.changeLifecycle(
                UUID.fromString(authentication.getName()),
                true,
                jobId,
                request.status()
        );
    }

    private UserAccount findUser(UUID userId) {
        return users.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found."));
    }
}
