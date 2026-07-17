package com.coderisk.publishing;

import com.coderisk.persistence.PublishedCommentJdbcStore;
import com.coderisk.pullrequest.PullRequestRecord;
import com.coderisk.repository.RepositoryRecord;
import com.coderisk.repository.RepositoryService;
import com.coderisk.review.ReviewRunRecord;
import com.coderisk.review.ReviewRunReport;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.UUID;

@Service
public class ReviewCommentPublisher {
    private final PublishedCommentJdbcStore commentStore;
    private final RepositoryService repositoryService;
    private final ExternalCommentPublisherRegistry publisherRegistry;

    public ReviewCommentPublisher(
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
            ReviewRunReport report,
            String approvedBy,
            String note
    ) {
        String body = renderBody(pullRequest, report, approvedBy, note);
        RepositoryRecord repository = repositoryService.get(pullRequest.repositoryId());
        ExternalComment externalComment = publisherRegistry.getPublisher(repository.provider())
                .publish(repository, pullRequest.number(), body);
        PublishedCommentRecord comment = new PublishedCommentRecord(
                UUID.randomUUID(),
                externalComment.provider(),
                pullRequest.id(),
                reviewRun.id(),
                null,
                body,
                externalComment.externalId(),
                externalComment.externalUrl(),
                OffsetDateTime.now()
        );
        commentStore.save(comment);
        return comment;
    }

    private String renderBody(
            PullRequestRecord pullRequest,
            ReviewRunReport report,
            String approvedBy,
            String note
    ) {
        return """
                ## CodeRisk Agent

                PR #%d was reviewed as %s risk with score %d.

                AI conclusion: %s

                Recommended action: %s

                Suggested tests:
                %s

                Approved by: %s
                Approval note: %s
                """.formatted(
                pullRequest.number(),
                report.overallRiskLevel(),
                report.riskScore(),
                report.aiAnalysis().conclusion(),
                report.aiAnalysis().recommendedAction(),
                String.join("\n", report.aiAnalysis().suggestedTests().stream()
                        .map(test -> "- " + test)
                        .toList()),
                blankToDefault(approvedBy, "unknown"),
                blankToDefault(note, "none")
        );
    }

    private String blankToDefault(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
