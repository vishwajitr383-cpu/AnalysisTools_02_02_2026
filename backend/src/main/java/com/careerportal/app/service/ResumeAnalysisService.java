package com.careerportal.app.service;

import com.careerportal.app.dto.AnalysisResponse;
import com.careerportal.app.model.JobPosting;
import com.careerportal.app.model.JobStatus;
import com.careerportal.app.model.ResumeAnalysis;
import com.careerportal.app.model.ResumeDocument;
import com.careerportal.app.model.UserAccount;
import com.careerportal.app.repository.JobPostingRepository;
import com.careerportal.app.repository.ResumeAnalysisRepository;
import com.careerportal.app.repository.ResumeDocumentRepository;
import com.careerportal.app.repository.UserAccountRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class ResumeAnalysisService {
    private static final Logger LOGGER = LoggerFactory.getLogger(ResumeAnalysisService.class);
    private static final Pattern TOKEN_PATTERN = Pattern.compile("[a-z][a-z0-9+#.]{1,}");
    private static final Set<String> STOP_WORDS = Set.of(
            "about", "after", "also", "and", "are", "for", "from", "have", "into",
            "its", "job", "our", "the", "their", "this", "with", "you", "your"
    );

    private final ResumeAnalysisRepository analyses;
    private final ResumeDocumentRepository resumes;
    private final JobPostingRepository jobs;
    private final UserAccountRepository users;
    private final AiModelClient aiModel;
    private final ObjectMapper objectMapper;

    public ResumeAnalysisService(
            ResumeAnalysisRepository analyses,
            ResumeDocumentRepository resumes,
            JobPostingRepository jobs,
            UserAccountRepository users,
            AiModelClient aiModel,
            ObjectMapper objectMapper
    ) {
        this.analyses = analyses;
        this.resumes = resumes;
        this.jobs = jobs;
        this.users = users;
        this.aiModel = aiModel;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public AnalysisResponse analyze(UUID userId, UUID resumeId, UUID jobId) {
        UserAccount user = users.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found."));
        ResumeDocument resume = resumes.findByIdAndUserId(resumeId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Resume not found."));
        if (resume.getExtractedText() == null || resume.getExtractedText().isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Resume has no extractable text.");
        }
        JobPosting job = null;
        if (jobId != null) {
            job = jobs.findById(jobId)
                    .filter(value -> value.getStatus() == JobStatus.PUBLISHED)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Published job not found."));
        }

        LocalInsights local = score(resume.getExtractedText(), job);
        AiInsights generated = requestAiInsights(resume.getExtractedText(), job);
        List<String> strengths = generated == null ? local.strengths() : normalize(generated.strengths());
        List<String> gaps = generated == null ? local.gaps() : normalize(generated.gaps());
        List<String> suggestions = generated == null
                ? local.suggestions()
                : normalize(generated.suggestions());
        String provider = generated == null ? "tfidf-cosine" : aiModel.provider();

        ResumeAnalysis result;
        try {
            result = analyses.save(new ResumeAnalysis(
                    user,
                    resume,
                    job,
                    local.overallScore(),
                    local.technicalScore(),
                    local.experienceScore(),
                    local.formattingScore(),
                    local.keywordScore(),
                    provider,
                    strengths,
                    gaps,
                    suggestions
            ));
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Analysis could not be saved.", exception);
        }
        return AnalysisResponse.from(result);
    }

    @Transactional(readOnly = true)
    public List<AnalysisResponse> history(UUID userId) {
        return analyses.findAllByUserIdOrderByAnalyzedAtDesc(userId)
                .stream()
                .map(AnalysisResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public AnalysisResponse get(UUID userId, UUID analysisId) {
        ResumeAnalysis analysis = analyses.findByIdAndUserId(analysisId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Analysis not found."));
        return AnalysisResponse.from(analysis);
    }

    private AiInsights requestAiInsights(String resumeText, JobPosting job) {
        try {
            var raw = aiModel.generate(buildPrompt(resumeText, job));
            if (raw.isEmpty()) return null;
            String json = raw.get().trim();
            int start = json.indexOf('{');
            int end = json.lastIndexOf('}');
            if (start < 0 || end <= start) {
                throw new IllegalArgumentException("AI response did not contain a JSON object.");
            }
            return objectMapper.readValue(json.substring(start, end + 1), AiInsights.class);
        } catch (RestClientException | IllegalStateException | JsonProcessingException | IllegalArgumentException exception) {
            LOGGER.warn(
                    "AI provider '{}' failed; using local analysis fallback ({})",
                    aiModel.provider(),
                    exception.getClass().getSimpleName()
            );
            return null;
        }
    }

    private LocalInsights score(String resumeText, JobPosting job) {
        String targetText = job == null
                ? "software engineer skills experience education projects leadership communication"
                : job.getTitle() + " " + job.getDescription() + " "
                + (job.getQualifications() == null ? "" : job.getQualifications()) + " "
                + String.join(" ", job.getRequiredSkills());
        List<String> resumeTokens = tokens(resumeText);
        List<String> targetTokens = tokens(targetText);
        Set<String> resumeTerms = new HashSet<>(resumeTokens);
        Set<String> targetTerms = new HashSet<>(targetTokens);
        Set<String> matched = new HashSet<>(resumeTerms);
        matched.retainAll(targetTerms);

        List<String> required = job == null || job.getRequiredSkills().isEmpty()
                ? topTerms(targetTokens, 12)
                : job.getRequiredSkills();
        List<String> strengths = required.stream()
                .filter(skill -> resumeText.toLowerCase(Locale.ROOT)
                        .contains(skill.toLowerCase(Locale.ROOT)))
                .distinct()
                .limit(10)
                .toList();
        List<String> gaps = required.stream()
                .filter(skill -> !resumeText.toLowerCase(Locale.ROOT)
                        .contains(skill.toLowerCase(Locale.ROOT)))
                .distinct()
                .limit(10)
                .toList();

        double keywordScore = required.isEmpty()
                ? 0
                : percentage(required.size() - gaps.size(), required.size());
        double similarityScore = cosineSimilarity(resumeTokens, targetTokens) * 100;
        double technicalScore = keywordScore;
        double experienceScore = job == null
                ? Math.min(100, Math.max(0, resumeTokens.size() / 4.0))
                : Math.min(100, similarityScore);
        double formattingScore = formattingScore(resumeText);
        double overall = 0.4 * technicalScore
                + 0.25 * experienceScore
                + 0.2 * formattingScore
                + 0.15 * keywordScore;

        List<String> suggestions = new ArrayList<>();
        if (gaps.isEmpty()) {
            suggestions.add("Keep your skills section aligned with the role requirements.");
        } else {
            suggestions.add("Add evidence for relevant requirements you have: "
                    + String.join(", ", gaps.subList(0, Math.min(5, gaps.size()))) + ".");
        }
        if (formattingScore < 75) {
            suggestions.add("Use clear Skills, Experience, and Education headings to improve ATS parsing.");
        }
        if (resumeTokens.size() < 80) {
            suggestions.add("Add concise, measurable achievements to provide more context for matching.");
        }
        if (strengths.isEmpty()) {
            strengths = matched.stream().limit(8).toList();
        }
        return new LocalInsights(
                round(overall),
                round(technicalScore),
                round(experienceScore),
                round(formattingScore),
                round(keywordScore),
                strengths,
                gaps,
                suggestions
        );
    }

    private double cosineSimilarity(List<String> first, List<String> second) {
        Map<String, Integer> firstFrequency = frequencies(first);
        Map<String, Integer> secondFrequency = frequencies(second);
        Set<String> vocabulary = new HashSet<>(firstFrequency.keySet());
        vocabulary.addAll(secondFrequency.keySet());
        double dot = 0;
        double firstNorm = 0;
        double secondNorm = 0;
        for (String term : vocabulary) {
            int documentFrequency = (firstFrequency.containsKey(term) ? 1 : 0)
                    + (secondFrequency.containsKey(term) ? 1 : 0);
            double idf = Math.log(3.0 / (documentFrequency + 1)) + 1;
            double firstWeight = firstFrequency.getOrDefault(term, 0) * idf;
            double secondWeight = secondFrequency.getOrDefault(term, 0) * idf;
            dot += firstWeight * secondWeight;
            firstNorm += firstWeight * firstWeight;
            secondNorm += secondWeight * secondWeight;
        }
        if (firstNorm == 0 || secondNorm == 0) return 0;
        return dot / (Math.sqrt(firstNorm) * Math.sqrt(secondNorm));
    }

    private Map<String, Integer> frequencies(List<String> terms) {
        Map<String, Integer> counts = new HashMap<>();
        terms.forEach(term -> counts.merge(term, 1, Integer::sum));
        return counts;
    }

    private List<String> tokens(String text) {
        return TOKEN_PATTERN.matcher(text.toLowerCase(Locale.ROOT))
                .results()
                .map(result -> result.group())
                .filter(token -> !STOP_WORDS.contains(token))
                .toList();
    }

    private List<String> topTerms(List<String> tokens, int limit) {
        return frequencies(tokens).entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(limit)
                .map(Map.Entry::getKey)
                .toList();
    }

    private double formattingScore(String text) {
        String normalized = text.toLowerCase(Locale.ROOT);
        List<String> headings = List.of(
                "experience", "education", "skills", "summary", "projects", "certifications"
        );
        long count = headings.stream().filter(normalized::contains).count();
        return Math.min(100, count * 100.0 / 4.0);
    }

    private List<String> normalize(List<String> values) {
        if (values == null) return List.of();
        return values.stream()
                .filter(value -> value != null && !value.isBlank())
                .map(String::trim)
                .limit(12)
                .toList();
    }

    private String buildPrompt(String resume, JobPosting job) {
        String jobContext = job == null
                ? "No target job was selected."
                : "Target role: " + job.getTitle() + "\n"
                + "Requirements: " + job.getDescription() + "\n"
                + "Required skills: " + String.join(", ", job.getRequiredSkills());
        return """
                Review the resume against the role context. Return only JSON with string arrays
                named strengths, gaps, and suggestions. Do not invent qualifications or claim
                the candidate has skills not present in the resume. Keep each item concise.

                ROLE CONTEXT:
                %s

                RESUME TEXT:
                %s
                """.formatted(jobContext, resume.substring(0, Math.min(resume.length(), 18000)));
    }

    private double percentage(int part, int total) {
        return total == 0 ? 0 : (double) part / total * 100;
    }

    private double round(double value) {
        return Math.round(Math.max(0, Math.min(100, value)) * 100.0) / 100.0;
    }

    private record AiInsights(List<String> strengths, List<String> gaps, List<String> suggestions) {
    }

    private record LocalInsights(
            double overallScore,
            double technicalScore,
            double experienceScore,
            double formattingScore,
            double keywordScore,
            List<String> strengths,
            List<String> gaps,
            List<String> suggestions
    ) {
    }
}
