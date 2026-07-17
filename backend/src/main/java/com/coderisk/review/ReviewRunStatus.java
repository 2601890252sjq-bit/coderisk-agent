package com.coderisk.review;

public enum ReviewRunStatus {
    PENDING,
    COLLECTING,
    INDEXING,
    EXECUTING_CHECKS,
    RETRIEVING,
    ANALYZING,
    VERIFYING,
    WAITING_HUMAN,
    PUBLISHING,
    DONE,
    FAILED,
    CANCELED
}
