package com.coderisk.publishing;

import com.coderisk.finding.FindingCategory;
import com.coderisk.finding.FindingRecord;
import com.coderisk.persistence.PublishedCommentJdbcStore;
import com.coderisk.pullrequest.PullRequestRecord;
import com.coderisk.repository.RepositoryRecord;
import com.coderisk.repository.RepositoryService;
import com.coderisk.review.ReviewRunRecord;
import com.coderisk.review.RiskLevel;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FindingCommentPublisherTest {

    @Test
    void publishesExternallyBeforeSavingAuditRecord() {
        PublishedCommentJdbcStore commentStore = mock(PublishedCommentJdbcStore.class);
        RepositoryService repositoryService = mock(RepositoryService.class);
        ExternalCommentPublisherRegistry registry = mock(ExternalCommentPublisherRegistry.class);
        ExternalCommentPublisher externalPublisher = mock(ExternalCommentPublisher.class);
        PullRequestRecord pullRequest = mock(PullRequestRecord.class);
        ReviewRunRecord reviewRun = mock(ReviewRunRecord.class);
        FindingRecord finding = mock(FindingRecord.class);
        RepositoryRecord repository = mock(RepositoryRecord.class);
        UUID repositoryId = UUID.randomUUID();
        UUID pullRequestId = UUID.randomUUID();
        UUID reviewRunId = UUID.randomUUID();
        UUID findingId = UUID.randomUUID();
        when(pullRequest.repositoryId()).thenReturn(repositoryId);
        when(pullRequest.id()).thenReturn(pullRequestId);
        when(pullRequest.number()).thenReturn(7);
        when(reviewRun.id()).thenReturn(reviewRunId);
        when(finding.id()).thenReturn(findingId);
        when(finding.severity()).thenReturn(RiskLevel.HIGH);
        when(finding.category()).thenReturn(FindingCategory.CORRECTNESS);
        when(finding.description()).thenReturn("Unsafe transition");
        when(finding.recommendation()).thenReturn("Restore validation");
        when(repository.provider()).thenReturn("github");
        when(repositoryService.get(repositoryId)).thenReturn(repository);
        when(registry.getPublisher("github")).thenReturn(externalPublisher);
        when(externalPublisher.publish(repository, 7, "approved override"))
                .thenReturn(new ExternalComment(
                        "github",
                        "98765",
                        "https://github.com/octo/demo/pull/7#issuecomment-98765"
                ));
        FindingCommentPublisher publisher =
                new FindingCommentPublisher(commentStore, repositoryService, registry);

        PublishedCommentRecord result = publisher.publish(
                pullRequest,
                reviewRun,
                finding,
                "approved override"
        );

        assertThat(result.provider()).isEqualTo("github");
        assertThat(result.externalCommentId()).isEqualTo("98765");
        assertThat(result.externalUrl())
                .isEqualTo("https://github.com/octo/demo/pull/7#issuecomment-98765");
        InOrder order = inOrder(externalPublisher, commentStore);
        order.verify(externalPublisher).publish(repository, 7, "approved override");
        order.verify(commentStore).save(result);
    }
}
