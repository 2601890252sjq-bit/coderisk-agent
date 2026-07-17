package com.coderisk.publishing;

import com.coderisk.ai.AiReviewResult;
import com.coderisk.persistence.PublishedCommentJdbcStore;
import com.coderisk.pullrequest.PullRequestRecord;
import com.coderisk.repository.RepositoryRecord;
import com.coderisk.repository.RepositoryService;
import com.coderisk.review.ReviewRunRecord;
import com.coderisk.review.ReviewRunReport;
import com.coderisk.review.RiskLevel;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReviewCommentPublisherTest {

    @Test
    void publishesReviewSummaryThroughRepositoryProvider() {
        PublishedCommentJdbcStore commentStore = mock(PublishedCommentJdbcStore.class);
        RepositoryService repositoryService = mock(RepositoryService.class);
        ExternalCommentPublisherRegistry registry = mock(ExternalCommentPublisherRegistry.class);
        ExternalCommentPublisher externalPublisher = mock(ExternalCommentPublisher.class);
        PullRequestRecord pullRequest = mock(PullRequestRecord.class);
        ReviewRunRecord reviewRun = mock(ReviewRunRecord.class);
        ReviewRunReport report = mock(ReviewRunReport.class);
        RepositoryRecord repository = mock(RepositoryRecord.class);
        UUID repositoryId = UUID.randomUUID();
        when(pullRequest.repositoryId()).thenReturn(repositoryId);
        when(pullRequest.id()).thenReturn(UUID.randomUUID());
        when(pullRequest.number()).thenReturn(7);
        when(reviewRun.id()).thenReturn(UUID.randomUUID());
        when(report.overallRiskLevel()).thenReturn(RiskLevel.HIGH);
        when(report.riskScore()).thenReturn(7);
        when(report.aiAnalysis()).thenReturn(new AiReviewResult(
                "spring-ai",
                "deterministic",
                "v1",
                "Human review required",
                "Payment flow changed",
                "Block merge",
                List.of("Run refund regression"),
                List.of(),
                0.9
        ));
        when(repository.provider()).thenReturn("github");
        when(repositoryService.get(repositoryId)).thenReturn(repository);
        when(registry.getPublisher("github")).thenReturn(externalPublisher);
        when(externalPublisher.publish(
                org.mockito.ArgumentMatchers.eq(repository),
                org.mockito.ArgumentMatchers.eq(7),
                org.mockito.ArgumentMatchers.anyString()
        )).thenReturn(new ExternalComment(
                "github",
                "98765",
                "https://github.com/octo/demo/pull/7#issuecomment-98765"
        ));
        ReviewCommentPublisher publisher =
                new ReviewCommentPublisher(commentStore, repositoryService, registry);

        PublishedCommentRecord result =
                publisher.publish(pullRequest, reviewRun, report, "lead", "ship after fix");

        ArgumentCaptor<String> bodyCaptor = ArgumentCaptor.forClass(String.class);
        verify(externalPublisher).publish(
                org.mockito.ArgumentMatchers.eq(repository),
                org.mockito.ArgumentMatchers.eq(7),
                bodyCaptor.capture()
        );
        assertThat(bodyCaptor.getValue())
                .contains("HIGH risk", "Human review required", "Approved by: lead");
        assertThat(result.externalUrl())
                .isEqualTo("https://github.com/octo/demo/pull/7#issuecomment-98765");
        InOrder order = inOrder(externalPublisher, commentStore);
        order.verify(externalPublisher).publish(
                org.mockito.ArgumentMatchers.eq(repository),
                org.mockito.ArgumentMatchers.eq(7),
                org.mockito.ArgumentMatchers.anyString()
        );
        order.verify(commentStore).save(result);
    }
}
