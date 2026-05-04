package com.example.clueness.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
public class SchedulerConfig {
    // Worker concurrency is now managed by RabbitMQ listener threads (see RabbitMQConfig).
}
