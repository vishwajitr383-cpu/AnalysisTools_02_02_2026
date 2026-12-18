package com.careerportal.app.repository;

import com.careerportal.app.model.JobPosting;
import com.careerportal.app.model.JobStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.time.LocalDate;
import java.util.UUID;

public interface JobPostingRepository extends JpaRepository<JobPosting, UUID> {
    List<JobPosting> findAllByStatusOrderByPostingDateDesc(JobStatus status);

    List<JobPosting> findAllByRecruiterIdOrderByCreatedAtDesc(UUID recruiterId);

    Optional<JobPosting> findByIdAndRecruiterId(UUID id, UUID recruiterId);

    List<JobPosting> findAllByStatusAndExpiresAtLessThanEqual(JobStatus status, LocalDate expiresAt);

    long countByStatus(JobStatus status);
}
