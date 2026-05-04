package com.example.clueness.service;

import com.example.clueness.model.Job;
import com.example.clueness.model.JobType;

public interface JobHandler {

    JobType getType();

    /**
     * Execute the job. Throw any exception to signal failure.
     * The return value is stored as the job's result.
     */
    String execute(Job job) throws Exception;
}
