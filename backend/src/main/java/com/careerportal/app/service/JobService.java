package com.careerportal.app.service;

import com.careerportal.app.dto.ApplicationResponse;
import com.careerportal.app.dto.ApplicationHistoryResponse;
import com.careerportal.app.dto.ApplicationStatusRequest;
import com.careerportal.app.dto.ApplicantResponse;
import com.careerportal.app.dto.JobRequest;
import com.careerportal.app.dto.JobResponse;
import com.careerportal.app.model.ApplicationStatus;
import com.careerportal.app.model.ApplicationStatusHistory;
import com.careerportal.app.model.CandidateProfile;
import com.careerportal.app.model.JobApplication;
import com.careerportal.app.model.JobPosting;
import com.careerportal.app.model.JobStatus;
import com.careerportal.app.model.ProfileSkill;
import com.careerportal.app.model.ResumeDocument;
import com.careerportal.app.model.ResumeAnalysis;
import com.careerportal.app.model.SavedJob;
import com.careerportal.app.model.UserAccount;
import com.careerportal.app.model.UserRole;
import com.careerportal.app.model.WorkMode;
import com.careerportal.app.repository.ApplicationStatusHistoryRepository;
import com.careerportal.app.repository.CandidateProfileRepository;
import com.careerportal.app.repository.JobApplicationRepository;
import com.careerportal.app.repository.JobPostingRepository;
import com.careerportal.app.repository.RefreshTokenRepository;
import com.careerportal.app.repository.ResumeDocumentRepository;
import com.careerportal.app.repository.ResumeAnalysisRepository;
import com.careerportal.app.repository.SavedJobRepository;
import com.careerportal.app.repository.UserAccountRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class JobService {
    private final JobPostingRepository jobs;
    private final UserAccountRepository users;
    private final CandidateProfileRepository profiles;
    private final SavedJobRepository savedJobs;
    private final JobApplicationRepository applications;
    private final ApplicationStatusHistoryRepository history;
    private final ResumeDocumentRepository resumes;
    private final ResumeAnalysisRepository analyses;
    private final JobAlertService jobAlerts;
    private final NotificationService notifications;

    public JobService(
            JobPostingRepository jobs,
            UserAccountRepository users,
            CandidateProfileRepository profiles,
            SavedJobRepository savedJobs,
            JobApplicationRepository applications,
            ApplicationStatusHistoryRepository history,
            ResumeDocumentRepository resumes,
            ResumeAnalysisRepository analyses,
            JobAlertService jobAlerts,
            NotificationService notifications
    ) {
        this.jobs = jobs;
        this.users = users;
        this.profiles = profiles;
        this.savedJobs = savedJobs;
        this.applications = applications;
        this.history = history;
        this.resumes = resumes;
        this.analyses = analyses;
        this.jobAlerts = jobAlerts;
        this.notifications = notifications;
    }

    @Transactional(readOnly = true)
    public List<JobResponse> search(
            String query,
            String location,
            String skills,
            String workMode,
            String experienceLevel,
            UUID userId
    ) {
        String normalizedQuery = normalize(query);
        String normalizedLocation = normalize(location);
        List<String> skillFilters = splitSkills(skills);
        WorkMode mode = parseMode(workMode);
        List<JobPosting> visible = jobs.findAllByStatusOrderByPostingDateDesc(JobStatus.PUBLISHED)
                .stream()
                .filter(job -> job.getExpiresAt() == null || !job.getExpiresAt().isBefore(LocalDate.now()))
                .filter(job -> matchesQuery(job, normalizedQuery))
                .filter(job -> normalizedLocation.isEmpty()
                        || job.getLocation().toLowerCase(Locale.ROOT).contains(normalizedLocation))
                .filter(job -> mode == null || job.getWorkMode() == mode)
                .filter(job -> experienceLevel == null || experienceLevel.isBlank()
                        || (job.getExperienceLevel() != null
                        && job.getExperienceLevel().equalsIgnoreCase(experienceLevel.trim())))
                .filter(job -> skillFilters.isEmpty() || skillFilters.stream().anyMatch(skill ->
                        job.getRequiredSkills().stream().anyMatch(required ->
                                required.equalsIgnoreCase(skill))))
                .toList();
        return visible.stream()
                .map(job -> toResponse(job, userId))
                .sorted((left, right) -> Double.compare(
                        right.matchPercentage(),
                        left.matchPercentage()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public JobResponse getPublicJob(UUID jobId, UUID userId) {
        JobPosting job = jobs.findById(jobId)
                .filter(value -> value.getStatus() == JobStatus.PUBLISHED)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Job not found."));
        return toResponse(job, userId);
    }

    @Transactional(readOnly = true)
    public List<JobResponse> recommendations(UUID userId) {
        return search(null, null, null, null, null, userId);
    }

    @Transactional(readOnly = true)
    public List<JobResponse> similarJobs(UUID jobId, UUID userId) {
        JobPosting selected = jobs.findById(jobId)
                .filter(job -> job.getStatus() == JobStatus.PUBLISHED)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Job not found."));
        return jobs.findAllByStatusOrderByPostingDateDesc(JobStatus.PUBLISHED).stream()
                .filter(job -> !job.getId().equals(jobId))
                .sorted((first, second) -> Integer.compare(
                        sharedSkillCount(second, selected),
                        sharedSkillCount(first, selected)
                ))
                .limit(10)
                .map(job -> toResponse(job, userId))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<JobResponse> trendingJobs(UUID userId) {
        List<JobPosting> activeJobs = jobs.findAllByStatusOrderByPostingDateDesc(JobStatus.PUBLISHED).stream()
                .filter(job -> job.getExpiresAt() == null || !job.getExpiresAt().isBefore(LocalDate.now()))
                .toList();
        var applicationCounts = activeJobs.stream()
                .collect(java.util.stream.Collectors.toMap(
                        JobPosting::getId,
                        job -> applications.countByJobId(job.getId())
                ));
        return activeJobs.stream()
                .sorted((first, second) -> Long.compare(
                        applicationCounts.get(second.getId()),
                        applicationCounts.get(first.getId())
                ))
                .limit(10)
                .map(job -> toResponse(job, userId))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<JobResponse> managedJobs(UUID recruiterId) {
        return jobs.findAllByRecruiterIdOrderByCreatedAtDesc(recruiterId)
                .stream()
                .map(job -> JobResponse.from(job, 0, false, false))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ApplicantResponse> applicants(UUID recruiterId, boolean admin, UUID jobId) {
        requireEditableJob(recruiterId, admin, jobId);
        return applications.findAllByJobIdOrderByAppliedAtDesc(jobId).stream()
                .map(application -> {
                    var candidate = application.getUser();
                    var profile = profiles.findByUserId(candidate.getId()).orElse(null);
                    return new ApplicantResponse(
                            application.getId(),
                            candidate.getFullName(),
                            profile != null && profile.isEmailVisible() ? candidate.getEmail() : null,
                            profile != null && profile.isPhoneVisible() ? candidate.getPhone() : null,
                            application.getStatus().name(),
                            application.getAppliedAt(),
                            application.getResume() == null ? null : application.getResume().getId(),
                            application.getAnalysis() == null ? null : application.getAnalysis().getId()
                    );
                })
                .toList();
    }

    @Transactional
    public JobResponse create(UUID recruiterId, JobRequest request) {
        UserAccount recruiter = requireUser(recruiterId);
        if (recruiter.getRole() != UserRole.RECRUITER && recruiter.getRole() != UserRole.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Recruiter access is required.");
        }
        if (request.publish() && recruiter.getRole() == UserRole.RECRUITER && !recruiter.isVerified()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Verify your email before publishing jobs.");
        }
        validateRequest(request);
        JobPosting job = new JobPosting(
                recruiter,
                request.title().trim(),
                request.companyName().trim(),
                normalizeNullable(request.industry()),
                normalizeNullable(request.headquarters()),
                request.location().trim(),
                request.workMode(),
                request.employmentType().trim().toUpperCase(Locale.ROOT),
                normalizeNullable(request.experienceLevel()),
                request.salaryMinLpa(),
                request.salaryMaxLpa(),
                request.description().trim(),
                normalizeNullable(request.qualifications()),
                request.expiresAt(),
                normalizeSkills(request.requiredSkills())
        );
        if (request.publish()) {
            job.setStatus(JobStatus.PUBLISHED);
        }
        JobPosting saved = jobs.save(job);
        if (saved.getStatus() == JobStatus.PUBLISHED) {
            jobAlerts.notifyMatchingUsers(saved);
        }
        return JobResponse.from(saved, 0, false, false);
    }

    @Transactional
    public JobResponse update(UUID recruiterId, boolean admin, UUID jobId, JobRequest request) {
        JobPosting job = requireEditableJob(recruiterId, admin, jobId);
        validateRequest(request);
        job.update(
                request.title().trim(),
                request.companyName().trim(),
                normalizeNullable(request.industry()),
                normalizeNullable(request.headquarters()),
                request.location().trim(),
                request.workMode(),
                request.employmentType().trim().toUpperCase(Locale.ROOT),
                normalizeNullable(request.experienceLevel()),
                request.salaryMinLpa(),
                request.salaryMaxLpa(),
                request.description().trim(),
                normalizeNullable(request.qualifications()),
                request.expiresAt(),
                normalizeSkills(request.requiredSkills())
        );
        boolean wasPublished = job.getStatus() == JobStatus.PUBLISHED;
        if (request.publish()) {
            if (!wasPublished && !admin && !job.getRecruiter().isVerified()) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Verify your email before publishing jobs.");
            }
            job.setStatus(JobStatus.PUBLISHED);
        }
        if (!wasPublished && job.getStatus() == JobStatus.PUBLISHED) {
            jobAlerts.notifyMatchingUsers(job);
        }
        return JobResponse.from(job, 0, false, false);
    }

    @Transactional
    public JobResponse changeLifecycle(
            UUID recruiterId,
            boolean admin,
            UUID jobId,
            JobStatus target
    ) {
        JobPosting job = requireEditableJob(recruiterId, admin, jobId);
        if (!canTransition(job.getStatus(), target)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Invalid job lifecycle transition from " + job.getStatus() + " to " + target + "."
            );
        }
        if (target == JobStatus.PUBLISHED && !admin && !job.getRecruiter().isVerified()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Verify your email before publishing jobs.");
        }
        job.setStatus(target);
        if (target == JobStatus.PUBLISHED) {
            jobAlerts.notifyMatchingUsers(job);
        }
        return JobResponse.from(job, 0, false, false);
    }

    @Transactional
    public JobResponse toggleSaved(UUID userId, UUID jobId) {
        JobPosting job = jobs.findById(jobId)
                .filter(value -> value.getStatus() == JobStatus.PUBLISHED)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Job not found."));
        savedJobs.findByUserIdAndJobId(userId, jobId).ifPresentOrElse(
                savedJobs::delete,
                () -> {
                    try {
                        savedJobs.save(new SavedJob(requireUser(userId), job));
                    } catch (DataIntegrityViolationException exception) {
                        throw new ResponseStatusException(HttpStatus.CONFLICT, "Job is already saved.");
                    }
                }
        );
        return toResponse(job, userId);
    }

    @Transactional(readOnly = true)
    public List<JobResponse> saved(UUID userId) {
        return savedJobs.findAllByUserIdOrderBySavedAtDesc(userId)
                .stream()
                .map(item -> toResponse(item.getJob(), userId))
                .toList();
    }

    @Transactional
    public ApplicationResponse apply(UUID userId, UUID jobId, UUID resumeId, UUID analysisId) {
        UserAccount user = requireUser(userId);
        if (!user.isVerified()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Verify your email before applying to jobs.");
        }
        JobPosting job = jobs.findById(jobId)
                .filter(value -> value.getStatus() == JobStatus.PUBLISHED)
                .filter(value -> value.getExpiresAt() == null
                        || !value.getExpiresAt().isBefore(LocalDate.now()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "This job is no longer accepting applications."
                ));
        if (applications.existsByUserIdAndJobId(userId, jobId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You have already applied to this job.");
        }
        ResumeAnalysis analysis = null;
        if (analysisId != null) {
            analysis = analyses.findByIdAndUserId(analysisId, userId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Selected analysis does not belong to this account."
                    ));
            if (analysis.getJob() == null || !analysis.getJob().getId().equals(jobId)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Selected analysis was not created for this job."
                );
            }
        }
        ResumeDocument resume = null;
        if (resumeId != null) {
            resume = resumes.findByIdAndUserId(resumeId, userId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Selected resume does not belong to this account."
                    ));
        } else if (analysis != null) {
            resume = analysis.getResume();
        }
        if (analysis != null && (resume == null || !analysis.getResume().getId().equals(resume.getId()))) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Selected analysis does not match the selected resume."
            );
        }
        JobApplication application;
        try {
            application = applications.save(new JobApplication(user, job, resume, analysis));
            history.save(new ApplicationStatusHistory(
                    application,
                    user,
                    null,
                    ApplicationStatus.APPLIED.name(),
                    "Application submitted"
            ));
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You have already applied to this job.");
        }
        String payload = "{\"jobId\":\"" + job.getId() + "\",\"applicationId\":\""
                + application.getId() + "\"}";
        notifications.create(
                user,
                "APPLICATION_SUBMITTED",
                "Application submitted",
                "Your application for " + job.getTitle() + " at " + job.getCompanyName() + " was submitted.",
                payload
        );
        notifications.create(
                job.getRecruiter(),
                "NEW_APPLICATION",
                "New application received",
                user.getFullName() + " applied for " + job.getTitle() + ".",
                payload
        );
        return ApplicationResponse.from(application, toResponse(job, userId));
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> applicationsFor(UUID userId) {
        return applications.findAllByUserIdOrderByAppliedAtDesc(userId)
                .stream()
                .map(application -> ApplicationResponse.from(
                        application,
                        toResponse(application.getJob(), userId)
                ))
                .toList();
    }

    @Transactional
    public ApplicationResponse changeApplicationStatus(
            UUID recruiterId,
            boolean admin,
            UUID applicationId,
            ApplicationStatusRequest request
    ) {
        JobApplication application = (admin
                ? applications.findById(applicationId)
                : applications.findByIdAndJobRecruiterId(applicationId, recruiterId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found."));
        ApplicationStatus current = application.getStatus();
        if (!canTransition(current, request.status())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Invalid application status transition from " + current + " to " + request.status() + "."
            );
        }
        application.updateStatus(request.status());
        history.save(new ApplicationStatusHistory(
                application,
                requireUser(recruiterId),
                current.name(),
                request.status().name(),
                normalizeNullable(request.note())
        ));
        notifications.create(
                application.getUser(),
                "APPLICATION_STATUS",
                "Application status updated",
                "Your application for " + application.getJob().getTitle()
                        + " is now " + request.status().name().replace('_', ' ').toLowerCase(Locale.ROOT) + ".",
                "{\"jobId\":\"" + application.getJob().getId()
                        + "\",\"applicationId\":\"" + application.getId() + "\"}"
        );
        return ApplicationResponse.from(application, toResponse(application.getJob(), application.getUser().getId()));
    }

    @Transactional
    public ApplicationResponse withdraw(UUID userId, UUID applicationId) {
        JobApplication application = applications.findByIdAndUserId(applicationId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found."));
        ApplicationStatus current = application.getStatus();
        if (current != ApplicationStatus.APPLIED
                && current != ApplicationStatus.UNDER_REVIEW
                && current != ApplicationStatus.SHORTLISTED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This application cannot be withdrawn.");
        }
        application.updateStatus(ApplicationStatus.WITHDRAWN);
        history.save(new ApplicationStatusHistory(
                application,
                requireUser(userId),
                current.name(),
                ApplicationStatus.WITHDRAWN.name(),
                "Withdrawn by candidate"
        ));
        notifications.create(
                application.getJob().getRecruiter(),
                "APPLICATION_WITHDRAWN",
                "Application withdrawn",
                application.getUser().getFullName() + " withdrew their application for "
                        + application.getJob().getTitle() + ".",
                "{\"jobId\":\"" + application.getJob().getId()
                        + "\",\"applicationId\":\"" + application.getId() + "\"}"
        );
        return ApplicationResponse.from(application, toResponse(application.getJob(), userId));
    }

    @Transactional(readOnly = true)
    public List<ApplicationHistoryResponse> applicationHistory(
            UUID requesterId,
            boolean admin,
            UUID applicationId
    ) {
        var applicationLookup = admin
                ? applications.findById(applicationId)
                : applications.findByIdAndUserId(applicationId, requesterId)
                .or(() -> applications.findByIdAndJobRecruiterId(applicationId, requesterId));
        JobApplication application = applicationLookup
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found."));
        return history.findAllByApplicationIdOrderByChangedAtAsc(application.getId())
                .stream()
                .map(ApplicationHistoryResponse::from)
                .toList();
    }

    private JobResponse toResponse(JobPosting job, UUID userId) {
        if (userId == null) {
            return JobResponse.from(job, 0, false, false);
        }
        boolean saved = savedJobs.existsByUserIdAndJobId(userId, job.getId());
        boolean applied = applications.existsByUserIdAndJobId(userId, job.getId());
        double match = matchScore(job, userId);
        return JobResponse.from(job, match, saved, applied);
    }

    private double matchScore(JobPosting job, UUID userId) {
        return profiles.findByUserId(userId)
                .map(profile -> {
                    List<String> skills = profile.getSkills().stream()
                            .map(ProfileSkill::getName)
                            .map(value -> value.toLowerCase(Locale.ROOT))
                            .toList();
                    int matches = (int) job.getRequiredSkills().stream()
                            .filter(required -> skills.contains(required.toLowerCase(Locale.ROOT)))
                            .count();
                    double skillScore = job.getRequiredSkills().isEmpty()
                            ? 0
                            : (double) matches / job.getRequiredSkills().size() * 80;
                    double locationScore = profile.getPreferredCities().stream()
                            .anyMatch(city -> job.getLocation().equalsIgnoreCase(city))
                            || profile.getCity() != null
                            && job.getLocation().equalsIgnoreCase(profile.getCity())
                            ? 20
                            : 0;
                    return Math.min(100, skillScore + locationScore);
                })
                .orElse(0.0);
    }

    private int sharedSkillCount(JobPosting first, JobPosting second) {
        return (int) first.getRequiredSkills().stream()
                .filter(skill -> second.getRequiredSkills().stream()
                        .anyMatch(other -> other.equalsIgnoreCase(skill)))
                .count();
    }

    private boolean matchesQuery(JobPosting job, String query) {
        if (query.isEmpty()) return true;
        return job.getTitle().toLowerCase(Locale.ROOT).contains(query)
                || job.getCompanyName().toLowerCase(Locale.ROOT).contains(query)
                || job.getDescription().toLowerCase(Locale.ROOT).contains(query)
                || job.getRequiredSkills().stream().anyMatch(skill ->
                skill.toLowerCase(Locale.ROOT).contains(query));
    }

    private JobPosting requireEditableJob(UUID recruiterId, boolean admin, UUID jobId) {
        return (admin ? jobs.findById(jobId) : jobs.findByIdAndRecruiterId(jobId, recruiterId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Job not found."));
    }

    private UserAccount requireUser(UUID userId) {
        return users.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found."));
    }

    private void validateRequest(JobRequest request) {
        if (request.workMode() == WorkMode.ANY) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A job must specify its work mode.");
        }
        if (request.salaryMinLpa() != null
                && request.salaryMaxLpa() != null
                && request.salaryMinLpa().compareTo(request.salaryMaxLpa()) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Minimum salary cannot exceed maximum salary.");
        }
        if (request.expiresAt() != null && request.expiresAt().isBefore(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Job expiry date must be in the future.");
        }
    }

    private boolean canTransition(JobStatus current, JobStatus target) {
        return switch (current) {
            case DRAFT -> target == JobStatus.PUBLISHED || target == JobStatus.CLOSED;
            case PUBLISHED -> target == JobStatus.PAUSED || target == JobStatus.CLOSED;
            case PAUSED -> target == JobStatus.PUBLISHED || target == JobStatus.CLOSED;
            case CLOSED -> false;
        };
    }

    private boolean canTransition(ApplicationStatus current, ApplicationStatus target) {
        return switch (current) {
            case APPLIED -> target == ApplicationStatus.UNDER_REVIEW
                    || target == ApplicationStatus.REJECTED
                    || target == ApplicationStatus.WITHDRAWN;
            case UNDER_REVIEW -> target == ApplicationStatus.SHORTLISTED
                    || target == ApplicationStatus.REJECTED
                    || target == ApplicationStatus.WITHDRAWN;
            case SHORTLISTED -> target == ApplicationStatus.HIRED
                    || target == ApplicationStatus.REJECTED
                    || target == ApplicationStatus.WITHDRAWN;
            case REJECTED, HIRED, WITHDRAWN -> false;
        };
    }

    private WorkMode parseMode(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return WorkMode.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown work mode.");
        }
    }

    private List<String> splitSkills(String skills) {
        if (skills == null || skills.isBlank()) return List.of();
        return normalizeSkills(List.of(skills.split(",")));
    }

    private List<String> normalizeSkills(List<String> values) {
        if (values == null) return List.of();
        return values.stream()
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .distinct()
                .toList();
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizeNullable(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
