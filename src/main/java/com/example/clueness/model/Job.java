package com.example.clueness.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "jobs")
public class Job {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private JobType type;

    @Column(columnDefinition = "TEXT")
    private String payload;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private JobStatus status;

    @Column(columnDefinition = "TEXT")
    private String result;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime scheduledAt;

    private LocalDateTime startedAt;
    private LocalDateTime completedAt;

    @Column(nullable = false)
    private int attempts;

    @Column(nullable = false)
    private int maxAttempts;

    protected Job() {}

    public Job(JobType type, String payload, LocalDateTime scheduledAt, int maxAttempts) {
        this.type = type;
        this.payload = payload;
        this.status = JobStatus.PENDING;
        this.createdAt = LocalDateTime.now();
        this.scheduledAt = scheduledAt != null ? scheduledAt : LocalDateTime.now();
        this.attempts = 0;
        this.maxAttempts = maxAttempts;
    }

    public UUID getId() { return id; }
    public JobType getType() { return type; }
    public String getPayload() { return payload; }
    public JobStatus getStatus() { return status; }
    public void setStatus(JobStatus status) { this.status = status; }
    public String getResult() { return result; }
    public void setResult(String result) { this.result = result; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getScheduledAt() { return scheduledAt; }
    public LocalDateTime getStartedAt() { return startedAt; }
    public void setStartedAt(LocalDateTime startedAt) { this.startedAt = startedAt; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
    public int getAttempts() { return attempts; }
    public void incrementAttempts() { this.attempts++; }
    public int getMaxAttempts() { return maxAttempts; }
}
