package com.careerportal.app.service;

import com.careerportal.app.dto.JobAlertRequest;
import com.careerportal.app.dto.JobAlertResponse;
import com.careerportal.app.model.JobAlert;
import com.careerportal.app.model.JobAlertDelivery;
import com.careerportal.app.model.JobPosting;
import com.careerportal.app.model.WorkMode;
import com.careerportal.app.repository.JobAlertDeliveryRepository;
import com.careerportal.app.repository.JobAlertRepository;
import com.careerportal.app.repository.UserAccountRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class JobAlertService {
    private final JobAlertRepository alerts;
    private final JobAlertDeliveryRepository deliveries;
    private final UserAccountRepository users;
    private final NotificationService notifications;

    public JobAlertService(
            JobAlertRepository alerts,
            JobAlertDeliveryRepository deliveries,
            UserAccountRepository users,
            NotificationService notifications
    ) {
        this.alerts = alerts;
        this.deliveries = deliveries;
        this.users = users;
        this.notifications = notifications;
    }

    @Transactional(readOnly = true)
    public List<JobAlertResponse> list(UUID userId) {
        return alerts.findAllByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(JobAlertResponse::from)
                .toList();
    }

    @Transactional
    public JobAlertResponse create(UUID userId, JobAlertRequest request) {
        if (request.workMode() == WorkMode.ANY) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a specific alert work mode.");
        }
        var user = users.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found."));
        JobAlert alert = alerts.save(new JobAlert(
                user,
                request.name().trim(),
                normalize(request.keywords()),
                normalize(request.location()),
                request.workMode(),
                request.minSalaryLpa()
        ));
        return JobAlertResponse.from(alert);
    }

    @Transactional
    public JobAlertResponse setActive(UUID userId, UUID alertId, boolean active) {
        JobAlert alert = alerts.findByIdAndUserId(alertId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Job alert not found."));
        alert.setActive(active);
        return JobAlertResponse.from(alert);
    }

    @Transactional
    public void delete(UUID userId, UUID alertId) {
        JobAlert alert = alerts.findByIdAndUserId(alertId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Job alert not found."));
        alerts.delete(alert);
    }

    @Transactional
    public void notifyMatchingUsers(JobPosting job) {
        for (JobAlert alert : alerts.findAllByActiveTrue()) {
            if (matches(alert, job)
                    && !deliveries.existsByAlertIdAndJobId(alert.getId(), job.getId())) {
                deliveries.save(new JobAlertDelivery(alert, job));
                notifications.create(
                        alert.getUser(),
                        "JOB_ALERT",
                        "New job matches: " + alert.getName(),
                        job.getTitle() + " at " + job.getCompanyName() + " — " + job.getLocation(),
                        "{\"jobId\":\"" + job.getId() + "\"}"
                );
            }
        }
    }

    private boolean matches(JobAlert alert, JobPosting job) {
        if (alert.getWorkMode() != null && alert.getWorkMode() != job.getWorkMode()) return false;
        if (alert.getLocation() != null
                && !job.getLocation().toLowerCase(Locale.ROOT)
                .contains(alert.getLocation().toLowerCase(Locale.ROOT))) return false;
        if (alert.getMinSalaryLpa() != null
                && (job.getSalaryMaxLpa() == null
                || job.getSalaryMaxLpa().compareTo(alert.getMinSalaryLpa()) < 0)) return false;
        if (alert.getKeywords() == null || alert.getKeywords().isBlank()) return true;
        String searchable = (job.getTitle() + " " + job.getCompanyName() + " "
                + job.getDescription() + " " + String.join(" ", job.getRequiredSkills()))
                .toLowerCase(Locale.ROOT);
        return List.of(alert.getKeywords().split(",")).stream()
                .map(String::trim)
                .filter(term -> !term.isEmpty())
                .anyMatch(searchable::contains);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
