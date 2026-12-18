package com.careerportal.app.dto;

public record DashboardStatsResponse(
        long applicationsSent,
        long shortlistedCount,
        long savedJobs,
        long resumes,
        long analysisCount,
        double latestAtsScore,
        double averageAtsScore
) {
}
