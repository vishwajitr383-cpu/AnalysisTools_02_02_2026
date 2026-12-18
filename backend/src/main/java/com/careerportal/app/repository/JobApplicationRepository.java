package com.careerportal.app.repository;

import com.careerportal.app.model.JobApplication;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.Collection;
import java.util.UUID;
import com.careerportal.app.model.ApplicationStatus;

public interface JobApplicationRepository extends JpaRepository<JobApplication, UUID> {
    List<JobApplication> findAllByUserIdOrderByAppliedAtDesc(UUID userId);

    List<JobApplication> findAllByJobIdOrderByAppliedAtDesc(UUID jobId);

    long countByJobId(UUID jobId);

    Optional<JobApplication> findByIdAndJobRecruiterId(UUID id, UUID recruiterId);

    Optional<JobApplication> findByIdAndUserId(UUID id, UUID userId);

    boolean existsByUserIdAndJobId(UUID userId, UUID jobId);

    boolean existsByResumeIdAndStatusIn(UUID resumeId, Collection<ApplicationStatus> statuses);

    long countByUserId(UUID userId);

    long countByJobRecruiterId(UUID recruiterId);

    long countByUserIdAndStatus(UUID userId, ApplicationStatus status);

    long countByStatus(ApplicationStatus status);
}
