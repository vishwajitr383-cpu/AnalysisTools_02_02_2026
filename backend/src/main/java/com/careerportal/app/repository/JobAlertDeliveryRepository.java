package com.careerportal.app.repository;

import com.careerportal.app.model.JobAlertDelivery;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface JobAlertDeliveryRepository extends JpaRepository<JobAlertDelivery, UUID> {
    boolean existsByAlertIdAndJobId(UUID alertId, UUID jobId);
}
