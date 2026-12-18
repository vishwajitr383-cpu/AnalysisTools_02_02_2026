package com.careerportal.app.service;

import com.careerportal.app.dto.AnalysisResponse;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Service
public class AnalysisReportService {
    public byte[] createPdf(AnalysisResponse analysis) {
        List<String> lines = new ArrayList<>();
        lines.add("CAREERPORTAL RESUME ANALYSIS");
        lines.add("");
        lines.add("Resume: " + analysis.resumeFileName());
        lines.add("Target role: " + (analysis.jobTitle() == null ? "General analysis" : analysis.jobTitle()));
        lines.add("Analyzed at: " + analysis.analyzedAt());
        lines.add("");
        lines.add("ATS score: " + analysis.overallAtsScore() + "%");
        lines.add("Technical skills: " + analysis.technicalSkillsScore() + "%");
        lines.add("Experience match: " + analysis.experienceMatchScore() + "%");
        lines.add("Formatting: " + analysis.formattingScore() + "%");
        lines.add("Keyword alignment: " + analysis.keywordDensityScore() + "%");
        lines.add("Analyzer: " + analysis.provider());
        lines.add("");
        addSection(lines, "Strengths", analysis.strengths());
        addSection(lines, "Skill gaps", analysis.skillGaps());
        addSection(lines, "Suggestions", analysis.suggestions());

        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            for (int start = 0; start < lines.size(); start += 42) {
                PDPage page = new PDPage();
                document.addPage(page);
                try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                    content.beginText();
                    content.setFont(font, 11);
                    content.newLineAtOffset(54, 740);
                    for (String line : lines.subList(start, Math.min(start + 42, lines.size()))) {
                        content.showText(ascii(line));
                        content.newLineAtOffset(0, -16);
                    }
                    content.endText();
                }
            }
            document.save(output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new IllegalStateException("Analysis report could not be generated.", exception);
        }
    }

    private void addSection(List<String> lines, String heading, List<String> values) {
        lines.add(heading + ":");
        if (values.isEmpty()) {
            lines.add("- None identified");
        } else {
            values.forEach(value -> lines.add("- " + value));
        }
        lines.add("");
    }

    private String ascii(String value) {
        String normalized = value.replaceAll("[^\\x20-\\x7E]", "?");
        return normalized.length() > 110 ? normalized.substring(0, 110) : normalized;
    }
}
