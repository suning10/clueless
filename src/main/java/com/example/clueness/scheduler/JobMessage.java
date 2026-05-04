package com.example.clueness.scheduler;

/**
 * Lightweight message published by the informer and consumed by workers.
 * Only the job ID is carried — the worker fetches fresh state from the DB
 * to avoid acting on stale data.
 */
public record JobMessage(String jobId, String jobType) {}
