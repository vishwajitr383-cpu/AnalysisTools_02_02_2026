package com.careerportal.app.repository;

import com.careerportal.app.model.ResumeDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ResumeDocumentRepository extends JpaRepository<ResumeDocument, UUID> {
    List<ResumeDocument> findAllByUserIdOrderByUploadedAtDesc(UUID userId);

    Optional<ResumeDocument> findByIdAndUserId(UUID id, UUID userId);

    Optional<ResumeDocument> findFirstByUserIdOrderByVersionNumberDesc(UUID userId);

    long countByUserId(UUID userId);
}
