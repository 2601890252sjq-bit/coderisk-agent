package com.coderisk.review;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class ReviewRunAsyncLauncher {
    private final ReviewRunWorker reviewRunWorker;

    public ReviewRunAsyncLauncher(ReviewRunWorker reviewRunWorker) {
        this.reviewRunWorker = reviewRunWorker;
    }

    @Async("reviewRunExecutor")
    public void launch(UUID reviewRunId) {
        reviewRunWorker.process(reviewRunId);
    }
}
