package com.careerportal.app.repository;

import com.careerportal.app.model.JobAlert;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface JobAlertRepository extends JpaRepository<JobAlert, UUID> {
    List<JobAlert> findAllByUserIdOrderByCreatedAtDesc(UUID userId);

    List<JobAlert> findAllByActiveTrue();

    Optional<JobAlert> findByIdAndUserId(UUID id, UUID userId);
}
