package com.careerportal.app.model;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "resume_analyses")
public class ResumeAnalysis {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccount user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "resume_id", nullable = false)
    private ResumeDocument resume;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "job_id")
    private JobPosting job;

    @Column(name = "overall_ats_score", nullable = false)
    private double overallAtsScore;

    @Column(name = "technical_skills_score", nullable = false)
    private double technicalSkillsScore;

    @Column(name = "experience_match_score", nullable = false)
    private double experienceMatchScore;

    @Column(name = "formatting_score", nullable = false)
    private double formattingScore;

    @Column(name = "keyword_density_score", nullable = false)
    private double keywordDensityScore;

    @Column(nullable = false, length = 40)
    private String provider;

    @ElementCollection
    @CollectionTable(name = "analysis_strengths", joinColumns = @JoinColumn(name = "analysis_id"))
    @Column(name = "item", nullable = false, length = 500)
    private List<String> strengths = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "analysis_skill_gaps", joinColumns = @JoinColumn(name = "analysis_id"))
    @Column(name = "item", nullable = false, length = 500)
    private List<String> skillGaps = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "analysis_suggestions", joinColumns = @JoinColumn(name = "analysis_id"))
    @Column(name = "item", nullable = false, length = 1000)
    private List<String> suggestions = new ArrayList<>();

    @Column(name = "analyzed_at", nullable = false)
    private Instant analyzedAt = Instant.now();

    protected ResumeAnalysis() {
    }

    public ResumeAnalysis(
            UserAccount user,
            ResumeDocument resume,
            JobPosting job,
            double overallAtsScore,
            double technicalSkillsScore,
            double experienceMatchScore,
            double formattingScore,
            double keywordDensityScore,
            String provider,
            List<String> strengths,
            List<String> skillGaps,
            List<String> suggestions
    ) {
        this.user = user;
        this.resume = resume;
        this.job = job;
        this.overallAtsScore = overallAtsScore;
        this.technicalSkillsScore = technicalSkillsScore;
        this.experienceMatchScore = experienceMatchScore;
        this.formattingScore = formattingScore;
        this.keywordDensityScore = keywordDensityScore;
        this.provider = provider;
        this.strengths = new ArrayList<>(strengths);
        this.skillGaps = new ArrayList<>(skillGaps);
        this.suggestions = new ArrayList<>(suggestions);
    }

    public UUID getId() { return id; }
    public UserAccount getUser() { return user; }
    public ResumeDocument getResume() { return resume; }
    public JobPosting getJob() { return job; }
    public double getOverallAtsScore() { return overallAtsScore; }
    public double getTechnicalSkillsScore() { return technicalSkillsScore; }
    public double getExperienceMatchScore() { return experienceMatchScore; }
    public double getFormattingScore() { return formattingScore; }
    public double getKeywordDensityScore() { return keywordDensityScore; }
    public String getProvider() { return provider; }
    public List<String> getStrengths() { return strengths; }
    public List<String> getSkillGaps() { return skillGaps; }
    public List<String> getSuggestions() { return suggestions; }
    public Instant getAnalyzedAt() { return analyzedAt; }
}
