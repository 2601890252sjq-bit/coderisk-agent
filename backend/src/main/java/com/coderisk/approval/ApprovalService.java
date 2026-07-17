package com.coderisk.approval;

import com.coderisk.finding.ApprovalStatus;
import com.coderisk.finding.FindingRecord;
import com.coderisk.persistence.FindingJdbcStore;
import com.coderisk.persistence.PublishedCommentJdbcStore;
import com.coderisk.persistence.ReviewRunJdbcStore;
import com.coderisk.pullrequest.PullRequestRecord;
import com.coderisk.pullrequest.PullRequestService;
import com.coderisk.publishing.FindingCommentPublisher;
import com.coderisk.publishing.PublishedCommentRecord;
import com.coderisk.review.ReviewRunRecord;
import com.coderisk.review.ReviewRunStateMachine;
import com.coderisk.review.ReviewRunStatus;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.Locale;
import java.util.UUID;

@Service
public class ApprovalService {
    private final FindingJdbcStore findingStore;
    private final ReviewRunJdbcStore reviewRunStore;
    private final PullRequestService pullRequestService;
    private final FindingCommentPublisher commentPublisher;
    private final ReviewRunStateMachine stateMachine = new ReviewRunStateMachine();

    public ApprovalService(
            FindingJdbcStore findingStore,
            ReviewRunJdbcStore reviewRunStore,
            PullRequestService pullRequestService,
            FindingCommentPublisher commentPublisher
    ) {
        this.findingStore = findingStore;
        this.reviewRunStore = reviewRunStore;
        this.pullRequestService = pullRequestService;
        this.commentPublisher = commentPublisher;
    }

    public FindingApprovalResult updateFindingApproval(UUID findingId, ApproveFindingRequest request) {
        FindingRecord finding = findingStore.get(findingId);
        ApprovalStatus status = parseApprovalStatus(request.status());
        FindingRecord updated = finding.withApproval(
                status,
                blankToDefault(request.approvedBy(), "reviewer"),
                OffsetDateTime.now(),
                request.comment()
        );
        findingStore.updateApproval(updated);
        return FindingApprovalResult.from(findingStore.get(findingId));
    }

    public PublishFindingCommentResult publishFindingComment(UUID findingId, PublishFindingCommentRequest request) {
        FindingRecord finding = findingStore.get(findingId);
        if (finding.publishedCommentId() != null) {
            throw new IllegalStateException("Finding already has a published comment.");
        }
        if (finding.requiresHumanApproval() && finding.approvalStatus() != ApprovalStatus.APPROVED) {
            throw new IllegalStateException("HIGH/CRITICAL findings must be approved before publishing.");
        }

        ReviewRunRecord reviewRun = reviewRunStore.get(finding.reviewRunId());
        PullRequestRecord pullRequest = pullRequestService.get(reviewRun.pullRequestId());

        if (reviewRun.status() == ReviewRunStatus.WAITING_HUMAN) {
            stateMachine.requireTransition(reviewRun.status(), ReviewRunStatus.PUBLISHING);
            reviewRunStore.updateStatus(reviewRun.id(), ReviewRunStatus.PUBLISHING);
        }

        PublishedCommentRecord comment = commentPublisher.publish(
                pullRequest,
                reviewRun,
                finding,
                request.commentOverride()
        );
        findingStore.updatePublishedCommentId(findingId, comment.id());
        maybeCompleteReviewRun(finding.reviewRunId());
        return new PublishFindingCommentResult(
                findingId,
                comment.id(),
                "https://github.com/mock/pull/" + pullRequest.number() + "#comment-" + comment.id()
        );
    }

    private void maybeCompleteReviewRun(UUID reviewRunId) {
        ReviewRunRecord reviewRun = reviewRunStore.get(reviewRunId);
        if (reviewRun.status() != ReviewRunStatus.PUBLISHING && reviewRun.status() != ReviewRunStatus.WAITING_HUMAN) {
            return;
        }

        var findings = findingStore.listByReviewRun(reviewRunId);
        boolean pendingRequired = findings.stream()
                .anyMatch(finding -> finding.requiresHumanApproval()
                        && finding.approvalStatus() == ApprovalStatus.PENDING);
        boolean unpublishedApproved = findings.stream()
                .anyMatch(finding -> finding.requiresHumanApproval()
                        && finding.approvalStatus() == ApprovalStatus.APPROVED
                        && finding.publishedCommentId() == null);

        if (pendingRequired || unpublishedApproved) {
            if (reviewRun.status() == ReviewRunStatus.WAITING_HUMAN && unpublishedApproved) {
                reviewRunStore.updateStatus(reviewRunId, ReviewRunStatus.PUBLISHING);
            }
            return;
        }

        if (reviewRun.status() == ReviewRunStatus.WAITING_HUMAN) {
            reviewRunStore.updateStatus(reviewRunId, ReviewRunStatus.DONE);
            return;
        }

        stateMachine.requireTransition(reviewRun.status(), ReviewRunStatus.DONE);
        reviewRunStore.updateStatus(reviewRunId, ReviewRunStatus.DONE);
    }

    private ApprovalStatus parseApprovalStatus(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Approval status is required.");
        }
        return ApprovalStatus.valueOf(value.trim().toUpperCase(Locale.ROOT));
    }

    private String blankToDefault(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
