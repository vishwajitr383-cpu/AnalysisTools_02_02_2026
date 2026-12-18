package com.careerportal.app.repository;

import com.careerportal.app.model.ResumeAnalysis;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ResumeAnalysisRepository extends JpaRepository<ResumeAnalysis, UUID> {
    List<ResumeAnalysis> findAllByUserIdOrderByAnalyzedAtDesc(UUID userId);

    Optional<ResumeAnalysis> findByIdAndUserId(UUID id, UUID userId);

    Optional<ResumeAnalysis> findFirstByUserIdOrderByAnalyzedAtDesc(UUID userId);

    long countByUserId(UUID userId);
}
