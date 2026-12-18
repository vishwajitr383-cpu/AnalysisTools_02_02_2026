package com.careerportal.app.dto;

import com.careerportal.app.model.ResumeAnalysis;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AnalysisResponse(
        UUID id,
        UUID resumeId,
        String resumeFileName,
        UUID jobId,
        String jobTitle,
        double overallAtsScore,
        double technicalSkillsScore,
        double experienceMatchScore,
        double formattingScore,
        double keywordDensityScore,
        String provider,
        List<String> strengths,
        List<String> skillGaps,
        List<String> suggestions,
        Instant analyzedAt
) {
    public static AnalysisResponse from(ResumeAnalysis analysis) {
        return new AnalysisResponse(
                analysis.getId(),
                analysis.getResume().getId(),
                analysis.getResume().getFileName(),
                analysis.getJob() == null ? null : analysis.getJob().getId(),
                analysis.getJob() == null ? null : analysis.getJob().getTitle(),
                analysis.getOverallAtsScore(),
                analysis.getTechnicalSkillsScore(),
                analysis.getExperienceMatchScore(),
                analysis.getFormattingScore(),
                analysis.getKeywordDensityScore(),
                analysis.getProvider(),
                List.copyOf(analysis.getStrengths()),
                List.copyOf(analysis.getSkillGaps()),
                List.copyOf(analysis.getSuggestions()),
                analysis.getAnalyzedAt()
        );
    }
}
