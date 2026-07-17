package com.coderisk.review;

import com.coderisk.agent.ReviewAgentLoop;
import com.coderisk.agent.ReviewAgentLoopResult;
import com.coderisk.finding.FindingService;
import com.coderisk.persistence.ReviewReportJdbcStore;
import com.coderisk.persistence.ReviewRunJdbcStore;
import com.coderisk.persistence.ReviewRunStatusEventJdbcStore;
import com.coderisk.pullrequest.PullRequestRecord;
import com.coderisk.pullrequest.PullRequestService;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class ReviewRunWorker {
    private final PullRequestService pullRequestService;
    private final ReviewAgentLoop reviewAgentLoop;
    private final ReviewRunJdbcStore reviewRunStore;
    private final ReviewReportJdbcStore reportStore;
    private final FindingService findingService;
    private final ReviewRunStatusEventJdbcStore statusEventStore;
    private final ReviewRunStateMachine stateMachine = new ReviewRunStateMachine();

    public ReviewRunWorker(
            PullRequestService pullRequestService,
            ReviewAgentLoop reviewAgentLoop,
            ReviewRunJdbcStore reviewRunStore,
            ReviewReportJdbcStore reportStore,
            FindingService findingService,
            ReviewRunStatusEventJdbcStore statusEventStore
    ) {
        this.pullRequestService = pullRequestService;
        this.reviewAgentLoop = reviewAgentLoop;
        this.reviewRunStore = reviewRunStore;
        this.reportStore = reportStore;
        this.findingService = findingService;
        this.statusEventStore = statusEventStore;
    }

    public void process(UUID reviewRunId) {
        ReviewRunRecord reviewRun = reviewRunStore.get(reviewRunId);
        try {
            PullRequestRecord pullRequest = pullRequestService.get(reviewRun.pullRequestId());
            transition(reviewRunId, ReviewRunStatus.PENDING, ReviewRunStatus.COLLECTING);

            ReviewAgentLoopResult loopResult = reviewAgentLoop.run(
                    pullRequest,
                    status -> transitionIfNeeded(reviewRunId, status)
            );

            ReviewRunReport report = new ReviewRunReport(
                    reviewRunId,
                    loopResult.riskAssessment().riskLevel(),
                    loopResult.riskAssessment().riskScore(),
                    "Rule-based review completed for PR #" + pullRequest.number() + ".",
                    loopResult.riskAssessment().ruleHits(),
                    loopResult.evidenceCards(),
                    loopResult.verifiedFindings(),
                    loopResult.rejectedFindings(),
                    loopResult.aiAnalysis(),
                    loopResult.agentTrace()
            );

            reportStore.save(report);
            findingService.saveVerifiedFindings(reviewRunId, loopResult.verifiedFindings());
            findingService.saveRejectedFindings(reviewRunId, loopResult.rejectedFindings());
            reviewRunStore.updateResult(
                    reviewRunId,
                    loopResult.reviewStatus(),
                    loopResult.riskAssessment().riskScore(),
                    loopResult.riskAssessment().riskLevel()
            );
            recordStatus(reviewRunId, loopResult.reviewStatus());
        } catch (RuntimeException exception) {
            reviewRunStore.updateStatus(reviewRunId, ReviewRunStatus.FAILED);
            recordStatus(reviewRunId, ReviewRunStatus.FAILED);
            throw exception;
        }
    }

    private void transitionIfNeeded(UUID reviewRunId, ReviewRunStatus targetStatus) {
        ReviewRunRecord current = reviewRunStore.get(reviewRunId);
        if (current.status() == targetStatus) {
            return;
        }
        if (stateMachine.canTransition(current.status(), targetStatus)) {
            transition(reviewRunId, current.status(), targetStatus);
        }
    }

    private void transition(UUID reviewRunId, ReviewRunStatus from, ReviewRunStatus to) {
        stateMachine.requireTransition(from, to);
        reviewRunStore.updateStatus(reviewRunId, to);
        recordStatus(reviewRunId, to);
    }

    private void recordStatus(UUID reviewRunId, ReviewRunStatus status) {
        statusEventStore.save(reviewRunId, status);
    }
}
