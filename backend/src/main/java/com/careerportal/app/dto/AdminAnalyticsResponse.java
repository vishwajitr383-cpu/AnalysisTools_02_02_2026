package com.careerportal.app.dto;

public record AdminAnalyticsResponse(
        long totalUsers,
        long candidates,
        long recruiters,
        long admins,
        long activeJobs,
        long applications,
        long analyses,
        long analysisAssistedApplications,
        long directApplications,
        double averageAtsScore
) {
}
