package com.careerportal.app.service;

import com.careerportal.app.model.JobStatus;
import com.careerportal.app.repository.JobPostingRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
public class JobExpiryService {
    private final JobPostingRepository jobs;

    public JobExpiryService(JobPostingRepository jobs) {
        this.jobs = jobs;
    }

    @Scheduled(cron = "${careerportal.jobs.expiry-cron:0 0 2 * * *}")
    @Transactional
    public void closeExpiredJobs() {
        jobs.findAllByStatusAndExpiresAtLessThanEqual(JobStatus.PUBLISHED, LocalDate.now())
                .forEach(job -> job.setStatus(JobStatus.CLOSED));
    }
}
