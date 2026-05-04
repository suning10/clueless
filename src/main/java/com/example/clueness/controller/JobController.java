package com.example.clueness.controller;

import com.example.clueness.model.Job;
import com.example.clueness.model.JobType;
import com.example.clueness.service.JobService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/jobs")
public class JobController {

    private final JobService jobService;

    public JobController(JobService jobService) {
        this.jobService = jobService;
    }

    /**
     * Submission — called by cron/DAG clients.
     *
     * POST /api/jobs
     * {
     *   "type": "PULL_RESTAURANT_COMMENTS",
     *   "payload": "{\"placeId\":\"ChIJ...\"}",
     *   "scheduledAt": "2026-05-03T10:00:00"   // optional, defaults to now
     * }
     */
    @PostMapping
    public ResponseEntity<?> submit(@RequestBody JobSubmitRequest request) {
        if (request.type() == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "type is required"));
        }
        Job job = jobService.submit(request.type(), request.payload(), request.scheduledAt());
        return ResponseEntity.ok(job);
    }

    /** Dashboard — list all jobs. */
    @GetMapping
    public ResponseEntity<List<Job>> listAll() {
        return ResponseEntity.ok(jobService.findAll());
    }

    /** Dashboard — single job status. */
    @GetMapping("/{id}")
    public ResponseEntity<?> getById(@PathVariable UUID id) {
        return jobService.findById(id)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    record JobSubmitRequest(JobType type, String payload, LocalDateTime scheduledAt) {}
}
