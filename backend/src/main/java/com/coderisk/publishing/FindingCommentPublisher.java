package com.coderisk.publishing;

import com.coderisk.finding.FindingRecord;
import com.coderisk.persistence.PublishedCommentJdbcStore;
import com.coderisk.pullrequest.PullRequestRecord;
import com.coderisk.review.ReviewRunRecord;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.UUID;

@Service
public class FindingCommentPublisher {
    private final PublishedCommentJdbcStore commentStore;

    public FindingCommentPublisher(PublishedCommentJdbcStore commentStore) {
        this.commentStore = commentStore;
    }

    public PublishedCommentRecord publish(
            PullRequestRecord pullRequest,
            ReviewRunRecord reviewRun,
            FindingRecord finding,
            String commentOverride
    ) {
        PublishedCommentRecord comment = new PublishedCommentRecord(
                UUID.randomUUID(),
                "github_mock",
                pullRequest.id(),
                reviewRun.id(),
                finding.id(),
                renderBody(pullRequest, finding, commentOverride),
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
