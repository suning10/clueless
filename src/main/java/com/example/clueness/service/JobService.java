package com.example.clueness.service;

import com.example.clueness.model.Job;
import com.example.clueness.model.JobStatus;
import com.example.clueness.model.JobType;
import com.example.clueness.repository.JobRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class JobService {

    private static final int DEFAULT_MAX_ATTEMPTS = 3;

    private final JobRepository jobRepository;

    public JobService(JobRepository jobRepository) {
        this.jobRepository = jobRepository;
    }

    @Transactional
    public Job submit(JobType type, String payload, LocalDateTime scheduledAt) {
        Job job = new Job(type, payload, scheduledAt, DEFAULT_MAX_ATTEMPTS);
        return jobRepository.save(job);
    }

    // Called by the informer before handing a job to the worker pool.
    // Returns false if the job was already claimed by another thread.
    @Transactional
    public boolean markRunning(Job job) {
        Job fresh = jobRepository.findById(job.getId()).orElse(null);
        if (fresh == null || fresh.getStatus() != JobStatus.PENDING) {
            return false;
        }
        fresh.setStatus(JobStatus.RUNNING);
        fresh.setStartedAt(LocalDateTime.now());
        fresh.incrementAttempts();
        jobRepository.save(fresh);
        return true;
    }

    @Transactional
    public void markCompleted(UUID jobId, String result) {
        jobRepository.findById(jobId).ifPresent(job -> {
            job.setStatus(JobStatus.COMPLETED);
            job.setResult(result);
            job.setCompletedAt(LocalDateTime.now());
            jobRepository.save(job);
        });
    }

    @Transactional
    public void markFailed(UUID jobId, String errorMessage, boolean retryable) {
        jobRepository.findById(jobId).ifPresent(job -> {
            if (retryable && job.getAttempts() < job.getMaxAttempts()) {
                job.setStatus(JobStatus.PENDING);
            } else {
                job.setStatus(JobStatus.FAILED);
                job.setCompletedAt(LocalDateTime.now());
            }
            job.setResult(errorMessage);
            jobRepository.save(job);
        });
    }

    public List<Job> findPendingJobsDue() {
        return jobRepository.findByStatusAndScheduledAtLessThanEqualOrderByScheduledAtAsc(
                JobStatus.PENDING, LocalDateTime.now());
    }

    public List<Job> findAll() {
        return jobRepository.findAll();
    }

    public Optional<Job> findById(UUID id) {
        return jobRepository.findById(id);
    }
}
