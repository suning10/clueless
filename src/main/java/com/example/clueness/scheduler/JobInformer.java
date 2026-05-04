package com.example.clueness.scheduler;

import com.example.clueness.config.RabbitMQConfig;
import com.example.clueness.model.Job;
import com.example.clueness.service.JobService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Informer — polls the DB for due PENDING jobs and publishes each one to
 * RabbitMQ, decoupling job discovery from job execution.
 *
 * Matches the "informer → worker poll" path in the design diagram.
 */
@Component
public class JobInformer {

    private static final Logger log = LoggerFactory.getLogger(JobInformer.class);

    private final JobService jobService;
    private final RabbitTemplate rabbitTemplate;

    public JobInformer(JobService jobService, RabbitTemplate rabbitTemplate) {
        this.jobService = jobService;
        this.rabbitTemplate = rabbitTemplate;
    }

    @Scheduled(fixedDelayString = "${scheduler.informer.poll-interval-ms:5000}")
    public void poll() {
        List<Job> due = jobService.findPendingJobsDue();
        if (due.isEmpty()) return;

        log.info("Informer found {} pending job(s)", due.size());

        for (Job job : due) {
            // Claim the job atomically before publishing — prevents double-dispatch
            // if multiple informer instances run (e.g., after horizontal scaling).
            if (!jobService.markRunning(job)) continue;

            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.EXCHANGE,
                    RabbitMQConfig.ROUTING_KEY,
                    new JobMessage(job.getId().toString(), job.getType().name())
            );
            log.info("Published job {} ({}) to queue", job.getId(), job.getType());
        }
    }
}
