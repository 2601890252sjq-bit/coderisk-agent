package com.coderisk.review;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public class ReviewRunStateMachine {
    private final Map<ReviewRunStatus, Set<ReviewRunStatus>> allowedTransitions = new EnumMap<>(ReviewRunStatus.class);

    public ReviewRunStateMachine() {
        allow(ReviewRunStatus.PENDING, ReviewRunStatus.COLLECTING, ReviewRunStatus.CANCELED);
        allow(ReviewRunStatus.COLLECTING, ReviewRunStatus.INDEXING, ReviewRunStatus.FAILED);
        allow(ReviewRunStatus.INDEXING, ReviewRunStatus.EXECUTING_CHECKS, ReviewRunStatus.FAILED);
        allow(ReviewRunStatus.EXECUTING_CHECKS, ReviewRunStatus.RETRIEVING, ReviewRunStatus.FAILED);
        allow(ReviewRunStatus.RETRIEVING, ReviewRunStatus.ANALYZING, ReviewRunStatus.FAILED);
        allow(ReviewRunStatus.ANALYZING, ReviewRunStatus.VERIFYING, ReviewRunStatus.FAILED);
        allow(ReviewRunStatus.VERIFYING, ReviewRunStatus.WAITING_HUMAN, ReviewRunStatus.DONE, ReviewRunStatus.FAILED);
        allow(ReviewRunStatus.WAITING_HUMAN, ReviewRunStatus.PUBLISHING, ReviewRunStatus.DONE, ReviewRunStatus.FAILED);
        allow(ReviewRunStatus.PUBLISHING, ReviewRunStatus.DONE, ReviewRunStatus.FAILED);
    }

    public boolean canTransition(ReviewRunStatus from, ReviewRunStatus to) {
        return allowedTransitions.getOrDefault(from, Set.of()).contains(to);
    }

    public void requireTransition(ReviewRunStatus from, ReviewRunStatus to) {
        if (!canTransition(from, to)) {
            throw new IllegalStateException("Invalid review run transition from " + from + " to " + to);
        }
    }

    private void allow(ReviewRunStatus from, ReviewRunStatus first, ReviewRunStatus... rest) {
        EnumSet<ReviewRunStatus> destinations = EnumSet.of(first, rest);
        allowedTransitions.put(from, destinations);
    }
}
