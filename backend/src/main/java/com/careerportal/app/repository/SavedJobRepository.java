package com.careerportal.app.repository;

import com.careerportal.app.model.SavedJob;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SavedJobRepository extends JpaRepository<SavedJob, UUID> {
    Optional<SavedJob> findByUserIdAndJobId(UUID userId, UUID jobId);

    List<SavedJob> findAllByUserIdOrderBySavedAtDesc(UUID userId);

    boolean existsByUserIdAndJobId(UUID userId, UUID jobId);

    long countByUserId(UUID userId);
}
