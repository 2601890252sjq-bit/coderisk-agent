package com.coderisk.review;

import com.coderisk.config.ReviewRunProperties;
import com.coderisk.finding.FindingService;
import com.coderisk.persistence.ReviewReportJdbcStore;
import com.coderisk.persistence.ReviewRunJdbcStore;
import com.coderisk.persistence.ReviewRunStatusEventJdbcStore;
import com.coderisk.publishing.PublishedCommentRecord;
import com.coderisk.publishing.ReviewCommentPublisher;
import com.coderisk.pullrequest.PullRequestRecord;
import com.coderisk.pullrequest.PullRequestService;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class ReviewRunService {
    private final PullRequestService pullRequestService;
    private final ReviewRunWorker reviewRunWorker;
    private final ReviewRunAsyncLauncher asyncLauncher;
    private final ReviewRunProperties reviewRunProperties;
    private final ReviewCommentPublisher commentPublisher;
    private final ReviewRunJdbcStore reviewRunStore;
    private final ReviewReportJdbcStore reportStore;
    private final ReviewRunStatusEventJdbcStore statusEventStore;
    private final FindingService findingService;
    private final ReviewRunStateMachine stateMachine = new ReviewRunStateMachine();

    public ReviewRunService(
            PullRequestService pullRequestService,
            ReviewRunWorker reviewRunWorker,
            ReviewRunAsyncLauncher asyncLauncher,
            ReviewRunProperties reviewRunProperties,
            ReviewCommentPublisher commentPublisher,
            ReviewRunJdbcStore reviewRunStore,
            ReviewReportJdbcStore reportStore,
            ReviewRunStatusEventJdbcStore statusEventStore,
            FindingService findingService
    ) {
        this.pullRequestService = pullRequestService;
        this.reviewRunWorker = reviewRunWorker;
        this.asyncLauncher = asyncLauncher;
        this.reviewRunProperties = reviewRunProperties;
        this.commentPublisher = commentPublisher;
        this.reviewRunStore = reviewRunStore;
        this.reportStore = reportStore;
        this.statusEventStore = statusEventStore;
        this.findingService = findingService;
    }

    public ReviewRunRecord create(UUID pullRequestId, CreateReviewRunRequest request) {
        pullRequestService.get(pullRequestId);

        ReviewRunRecord reviewRun = new ReviewRunRecord(
                UUID.randomUUID(),
                pullRequestId,
                ReviewRunStatus.PENDING,
                request.triggerType() == null || request.triggerType().isBlank() ? "manual" : request.triggerType(),
                0,
                com.coderisk.review.RiskLevel.LOW,
                OffsetDateTime.now()
        );

        reviewRunStore.save(reviewRun);
        statusEventStore.save(reviewRun.id(), ReviewRunStatus.PENDING);

        if (reviewRunProperties.isSyncMode()) {
            reviewRunWorker.process(reviewRun.id());
        } else {
            asyncLauncher.launch(reviewRun.id());
        }

        return reviewRunStore.get(reviewRun.id());
    }

    public ReviewRunRecord get(UUID reviewRunId) {
        return reviewRunStore.get(reviewRunId);
    }

    public ReviewRunReport getReport(UUID reviewRunId) {
        get(reviewRunId);
        return reportStore.get(reviewRunId);
    }

    public List<ReviewRunStatusEvent> getTimeline(UUID reviewRunId) {
        get(reviewRunId);
        return statusEventStore.listByReviewRun(reviewRunId);
    }

    public ReviewApprovalResult approve(UUID reviewRunId, ApproveReviewRunRequest request) {
        ReviewRunRecord current = get(reviewRunId);
        if (current.status() != ReviewRunStatus.PUBLISHING) {
            stateMachine.requireTransition(current.status(), ReviewRunStatus.PUBLISHING);
            reviewRunStore.updateStatus(reviewRunId, ReviewRunStatus.PUBLISHING);
        }
        ReviewRunRecord publishing = get(reviewRunId);

        PullRequestRecord pullRequest = pullRequestService.get(current.pullRequestId());
        PublishedCommentRecord publishedComment = commentPublisher.publish(
                pullRequest,
                publishing,
                getReport(reviewRunId),
                request.approvedBy(),
                request.note()
        );

        stateMachine.requireTransition(publishing.status(), ReviewRunStatus.DONE);
        reviewRunStore.updateStatus(reviewRunId, ReviewRunStatus.DONE);
        ReviewRunRecord done = get(reviewRunId);
        return new ReviewApprovalResult(done, publishedComment);
    }
}
