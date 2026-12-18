package com.careerportal.app.service;

import com.careerportal.app.dto.AdminAnalyticsResponse;
import com.careerportal.app.dto.DashboardStatsResponse;
import com.careerportal.app.model.ApplicationStatus;
import com.careerportal.app.model.JobStatus;
import com.careerportal.app.model.ResumeAnalysis;
import com.careerportal.app.model.UserRole;
import com.careerportal.app.repository.JobApplicationRepository;
import com.careerportal.app.repository.JobPostingRepository;
import com.careerportal.app.repository.ResumeAnalysisRepository;
import com.careerportal.app.repository.ResumeDocumentRepository;
import com.careerportal.app.repository.SavedJobRepository;
import com.careerportal.app.repository.UserAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class DashboardService {
    private final JobApplicationRepository applications;
    private final SavedJobRepository savedJobs;
    private final ResumeDocumentRepository resumes;
    private final ResumeAnalysisRepository analyses;
    private final UserAccountRepository users;
    private final JobPostingRepository jobs;

    public DashboardService(
            JobApplicationRepository applications,
            SavedJobRepository savedJobs,
            ResumeDocumentRepository resumes,
            ResumeAnalysisRepository analyses,
            UserAccountRepository users,
            JobPostingRepository jobs
    ) {
        this.applications = applications;
        this.savedJobs = savedJobs;
        this.resumes = resumes;
        this.analyses = analyses;
        this.users = users;
        this.jobs = jobs;
    }

    @Transactional(readOnly = true)
    public DashboardStatsResponse candidateStats(UUID userId) {
        List<ResumeAnalysis> history = analyses.findAllByUserIdOrderByAnalyzedAtDesc(userId);
        double latest = history.isEmpty() ? 0 : history.get(0).getOverallAtsScore();
        double average = history.stream()
                .mapToDouble(ResumeAnalysis::getOverallAtsScore)
                .average()
                .orElse(0);
        return new DashboardStatsResponse(
                applications.countByUserId(userId),
                applications.countByUserIdAndStatus(userId, ApplicationStatus.SHORTLISTED),
                savedJobs.countByUserId(userId),
                resumes.countByUserId(userId),
                history.size(),
                latest,
                average
        );
    }

    @Transactional(readOnly = true)
    public AdminAnalyticsResponse adminStats() {
        List<ResumeAnalysis> history = analyses.findAll();
        double average = history.stream()
                .mapToDouble(ResumeAnalysis::getOverallAtsScore)
                .average()
                .orElse(0);
        long totalApplications = applications.count();
        long analysisAssisted = applications.findAll().stream()
                .filter(application -> application.getAnalysis() != null)
                .count();
        return new AdminAnalyticsResponse(
                users.count(),
                users.countByRole(UserRole.CANDIDATE),
                users.countByRole(UserRole.RECRUITER),
                users.countByRole(UserRole.ADMIN),
                jobs.countByStatus(JobStatus.PUBLISHED),
                totalApplications,
                history.size(),
                analysisAssisted,
                Math.max(0, totalApplications - analysisAssisted),
                average
        );
    }
}
