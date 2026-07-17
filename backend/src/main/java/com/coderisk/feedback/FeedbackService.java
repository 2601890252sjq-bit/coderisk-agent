package com.coderisk.feedback;

import com.coderisk.finding.FindingRecord;
import com.coderisk.persistence.EvalCaseJdbcStore;
import com.coderisk.persistence.FeedbackJdbcStore;
import com.coderisk.persistence.FindingJdbcStore;
import com.coderisk.persistence.ReviewRunJdbcStore;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.UUID;

@Service
public class FeedbackService {
    private final FeedbackJdbcStore feedbackStore;
    private final FindingJdbcStore findingStore;
    private final ReviewRunJdbcStore reviewRunStore;
    private final EvalCaseJdbcStore evalCaseStore;

    public FeedbackService(
            FeedbackJdbcStore feedbackStore,
            FindingJdbcStore findingStore,
            ReviewRunJdbcStore reviewRunStore,
            EvalCaseJdbcStore evalCaseStore
    ) {
        this.feedbackStore = feedbackStore;
        this.findingStore = findingStore;
        this.reviewRunStore = reviewRunStore;
        this.evalCaseStore = evalCaseStore;
    }

    public FeedbackRecord submit(UUID findingId, SubmitFeedbackRequest request) {
        FindingRecord finding = findingStore.get(findingId);
        reviewRunStore.get(finding.reviewRunId());

        UUID evalCaseId = null;
        if (request.addToEvalDataset()) {
            String notes = "Feedback label=%s; finding=%s; comment=%s".formatted(
                    request.label(),
                    finding.title(),
                    request.comment() == null ? "" : request.comment()
            );
            evalCaseId = evalCaseStore.create(finding.reviewRunId(), findingId, notes);
        }

        FeedbackRecord feedback = new FeedbackRecord(
                UUID.randomUUID(),
                findingId,
                request.label(),
                request.comment() == null ? "" : request.comment(),
                evalCaseId,
                OffsetDateTime.now()
        );
        feedbackStore.save(feedback, request.addToEvalDataset());
        return feedbackStore.get(feedback.id());
    }

    public FeedbackSummary summarize(UUID reviewRunId) {
        reviewRunStore.get(reviewRunId);
        var byLabel = feedbackStore.countByLabel(reviewRunId);
        int total = byLabel.values().stream().mapToInt(Integer::intValue).sum();
        return new FeedbackSummary(reviewRunId, total, byLabel);
    }
}
