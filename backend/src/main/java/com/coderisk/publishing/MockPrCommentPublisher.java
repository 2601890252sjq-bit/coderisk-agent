package com.coderisk.publishing;

import com.coderisk.persistence.PublishedCommentJdbcStore;
import com.coderisk.pullrequest.PullRequestRecord;
import com.coderisk.review.ReviewRunRecord;
import com.coderisk.review.ReviewRunReport;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.UUID;

@Service
public class MockPrCommentPublisher {
    private final PublishedCommentJdbcStore commentStore;

    public MockPrCommentPublisher(PublishedCommentJdbcStore commentStore) {
        this.commentStore = commentStore;
    }

    public PublishedCommentRecord publish(
            PullRequestRecord pullRequest,
            ReviewRunRecord reviewRun,
            ReviewRunReport report,
            String approvedBy,
            String note
    ) {
        PublishedCommentRecord comment = new PublishedCommentRecord(
                UUID.randomUUID(),
                "github_mock",
                pullRequest.id(),
                reviewRun.id(),
                null,
                renderBody(pullRequest, report, approvedBy, note),
                OffsetDateTime.now()
        );
        commentStore.save(comment);
        return comment;
    }

    public PublishedCommentRecord get(UUID id) {
        return commentStore.get(id);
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
