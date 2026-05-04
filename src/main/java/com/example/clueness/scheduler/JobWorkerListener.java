package com.example.clueness.scheduler;

import com.example.clueness.config.RabbitMQConfig;
import com.example.clueness.model.Job;
import com.example.clueness.model.JobType;
import com.example.clueness.service.JobHandler;
import com.example.clueness.service.JobService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Worker — consumes job messages from RabbitMQ and executes them.
 * Concurrency is controlled by the listener container factory (3–10 threads).
 *
 * Retry logic lives in the DB: markFailed() with retryable=true sets the job
 * back to PENDING so the informer re-publishes it on the next poll.
 * Messages that fail at the infrastructure level (e.g. deserialization) are
 * routed to the Dead Letter Queue for manual inspection.
 */
@Component
public class JobWorkerListener {

    private static final Logger log = LoggerFactory.getLogger(JobWorkerListener.class);

    private final JobService jobService;
    private final Map<JobType, JobHandler> handlers;

    public JobWorkerListener(JobService jobService, List<JobHandler> handlerList) {
        this.jobService = jobService;
        this.handlers = handlerList.stream()
                .collect(Collectors.toMap(JobHandler::getType, Function.identity()));
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE)
    public void onJobMessage(JobMessage message) {
        UUID jobId = UUID.fromString(message.jobId());
        JobType jobType = JobType.valueOf(message.jobType());

        log.info("Worker received job {} (type={})", jobId, jobType);

        Job job = jobService.findById(jobId).orElse(null);
        if (job == null) {
            log.warn("Job {} not found — already deleted or never persisted, skipping", jobId);
            return;
        }

        JobHandler handler = handlers.get(jobType);
        if (handler == null) {
            log.error("No handler registered for job type {}", jobType);
            jobService.markFailed(jobId, "No handler for type: " + jobType, false);
            return;
        }

        try {
            String result = handler.execute(job);
            jobService.markCompleted(jobId, result);
            log.info("Job {} completed successfully", jobId);
        } catch (Exception e) {
            log.error("Job {} failed: {}", jobId, e.getMessage());
            // retryable=true lets JobService decide based on attempts vs maxAttempts.
            // If retryable, status goes back to PENDING and the informer will re-publish.
            jobService.markFailed(jobId, e.getMessage(), true);
        }
    }
}
