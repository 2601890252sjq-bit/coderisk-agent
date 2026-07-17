package com.coderisk.publishing;

import com.coderisk.finding.FindingRecord;
import com.coderisk.persistence.PublishedCommentJdbcStore;
import com.coderisk.pullrequest.PullRequestRecord;
import com.coderisk.repository.RepositoryRecord;
import com.coderisk.repository.RepositoryService;
import com.coderisk.review.ReviewRunRecord;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.UUID;

@Service
public class FindingCommentPublisher {
    private final PublishedCommentJdbcStore commentStore;
    private final RepositoryService repositoryService;
    private final ExternalCommentPublisherRegistry publisherRegistry;

    public FindingCommentPublisher(
            PublishedCommentJdbcStore commentStore,
            RepositoryService repositoryService,
            ExternalCommentPublisherRegistry publisherRegistry
    ) {
        this.commentStore = commentStore;
        this.repositoryService = repositoryService;
        this.publisherRegistry = publisherRegistry;
    }

    public PublishedCommentRecord publish(
            PullRequestRecord pullRequest,
            ReviewRunRecord reviewRun,
            FindingRecord finding,
            String commentOverride
    ) {
        String body = renderBody(pullRequest, finding, commentOverride);
        RepositoryRecord repository = repositoryService.get(pullRequest.repositoryId());
        ExternalComment externalComment = publisherRegistry.getPublisher(repository.provider())
                .publish(repository, pullRequest.number(), body);
        PublishedCommentRecord comment = new PublishedCommentRecord(
                UUID.randomUUID(),
                externalComment.provider(),
                pullRequest.id(),
                reviewRun.id(),
                finding.id(),
                body,
                externalComment.externalId(),
                externalComment.externalUrl(),
                OffsetDateTime.now()
        );
        commentStore.save(comment);
        return comment;
    }

    private String renderBody(PullRequestRecord pullRequest, FindingRecord finding, String commentOverride) {
        if (commentOverride != null && !commentOverride.isBlank()) {
            return commentOverride;
        }
        return """
                ## CodeRisk Agent Finding

                PR #%d
                Severity: %s
                Category: %s

                %s

                Recommendation: %s
                """.formatted(
                pullRequest.number(),
                finding.severity(),
                finding.category().toJson(),
                finding.description(),
                finding.recommendation()
        );
    }
}
