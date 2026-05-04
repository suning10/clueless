package com.example.clueness.service.jobs;

import com.example.clueness.model.Job;
import com.example.clueness.model.JobType;
import com.example.clueness.service.JobHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Stub for pulling restaurant reviews into the local DB.
 * Replace the body of execute() once the comments data source is decided.
 *
 * Expected payload JSON: { "placeId": "ChIJ..." }
 */
@Component
public class PullRestaurantCommentsJobHandler implements JobHandler {

    private static final Logger log = LoggerFactory.getLogger(PullRestaurantCommentsJobHandler.class);

    @Override
    public JobType getType() {
        return JobType.PULL_RESTAURANT_COMMENTS;
    }

    @Override
    public String execute(Job job) throws Exception {
        log.info("Pulling restaurant comments for payload: {}", job.getPayload());
        // TODO: call Google Places review endpoint and persist to local DB
        return "stub: no comments pulled yet";
    }
}
