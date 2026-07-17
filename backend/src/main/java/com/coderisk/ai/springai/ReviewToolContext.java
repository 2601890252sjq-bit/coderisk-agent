package com.coderisk.ai.springai;

import com.coderisk.ai.AiReviewContext;
import com.coderisk.pullrequest.PullRequestRecord;

public final class ReviewToolContext {
    private static final ThreadLocal<AiReviewContext> CONTEXT = new ThreadLocal<>();

    private ReviewToolContext() {
    }

    public static void set(AiReviewContext context) {
        CONTEXT.set(context);
    }

    public static AiReviewContext require() {
        AiReviewContext context = CONTEXT.get();
        if (context == null) {
            throw new IllegalStateException("Review tool context is not set for the current thread.");
        }
        return context;
    }

    public static PullRequestRecord requirePullRequest() {
        return require().pullRequest();
    }

    public static void clear() {
        CONTEXT.remove();
    }
}
