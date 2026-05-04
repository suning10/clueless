package com.example.clueness.repository;

import com.example.clueness.model.Job;
import com.example.clueness.model.JobStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface JobRepository extends JpaRepository<Job, UUID> {

    List<Job> findByStatusAndScheduledAtLessThanEqualOrderByScheduledAtAsc(
            JobStatus status, LocalDateTime now);

    List<Job> findByStatusOrderByCreatedAtDesc(JobStatus status);
}
