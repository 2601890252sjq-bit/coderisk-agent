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
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReviewRunServiceTest {

    @Test
    void retriesPublishingWhenPreviousExternalCallFailed() {
        PullRequestService pullRequestService = mock(PullRequestService.class);
        ReviewRunWorker reviewRunWorker = mock(ReviewRunWorker.class);
        ReviewRunAsyncLauncher asyncLauncher = mock(ReviewRunAsyncLauncher.class);
        ReviewCommentPublisher commentPublisher = mock(ReviewCommentPublisher.class);
        ReviewRunJdbcStore reviewRunStore = mock(ReviewRunJdbcStore.class);
        ReviewReportJdbcStore reportStore = mock(ReviewReportJdbcStore.class);
        ReviewRunStatusEventJdbcStore statusEventStore = mock(ReviewRunStatusEventJdbcStore.class);
        FindingService findingService = mock(FindingService.class);
        UUID reviewRunId = UUID.randomUUID();
        UUID pullRequestId = UUID.randomUUID();
        ReviewRunRecord publishing = new ReviewRunRecord(
                reviewRunId,
                pullRequestId,
                ReviewRunStatus.PUBLISHING,
                "manual",
                7,
                RiskLevel.HIGH,
                OffsetDateTime.now()
        );
        ReviewRunRecord done = new ReviewRunRecord(
                reviewRunId,
                pullRequestId,
                ReviewRunStatus.DONE,
                "manual",
                7,
                RiskLevel.HIGH,
                publishing.createdAt()
        );
        PullRequestRecord pullRequest = mock(PullRequestRecord.class);
        ReviewRunReport report = mock(ReviewRunReport.class);
        PublishedCommentRecord comment = mock(PublishedCommentRecord.class);
        when(reviewRunStore.get(reviewRunId))
                .thenReturn(publishing, publishing, publishing, done);
        when(pullRequestService.get(pullRequestId)).thenReturn(pullRequest);
        when(reportStore.get(reviewRunId)).thenReturn(report);
        when(commentPublisher.publish(pullRequest, publishing, report, "lead", "retry"))
                .thenReturn(comment);
        ReviewRunService service = new ReviewRunService(
                pullRequestService,
                reviewRunWorker,
                asyncLauncher,
                new ReviewRunProperties("sync"),
                commentPublisher,
                reviewRunStore,
                reportStore,
                statusEventStore,
                findingService
        );

        ReviewApprovalResult result =
                service.approve(reviewRunId, new ApproveReviewRunRequest("lead", "retry"));

        assertThat(result.reviewRun().status()).isEqualTo(ReviewRunStatus.DONE);
        assertThat(result.publishedComment()).isSameAs(comment);
        verify(reviewRunStore).updateStatus(reviewRunId, ReviewRunStatus.DONE);
    }
}
