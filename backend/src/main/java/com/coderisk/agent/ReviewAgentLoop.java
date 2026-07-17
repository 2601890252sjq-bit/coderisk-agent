package com.coderisk.agent;

import com.coderisk.ai.AiReviewAgent;
import com.coderisk.ai.AiReviewContext;
import com.coderisk.ai.AiReviewResult;
import com.coderisk.pullrequest.PullRequestRecord;
import com.coderisk.finding.FindingBuilder;
import com.coderisk.finding.FindingRecord;
import com.coderisk.finding.RejectedFindingRecord;
import com.coderisk.rag.EvidenceCard;
import com.coderisk.rag.EvidenceCardService;
import com.coderisk.rag.RagRetriever;
import com.coderisk.risk.ChangedFileRiskInput;
import com.coderisk.risk.RiskAssessment;
import com.coderisk.risk.RiskAssessmentInput;
import com.coderisk.risk.RiskRuleEngine;
import com.coderisk.review.ReviewRunStatus;
import com.coderisk.review.RiskLevel;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

@Service
public class ReviewAgentLoop {
    private final RiskRuleEngine riskRuleEngine;
    private final RagRetriever ragRetriever;
    private final EvidenceCardService evidenceCardService;
    private final AiReviewAgent aiReviewAgent;
    private final FindingBuilder findingBuilder;
    private final FindingVerifier findingVerifier;

    public ReviewAgentLoop(
            RiskRuleEngine riskRuleEngine,
            RagRetriever ragRetriever,
            EvidenceCardService evidenceCardService,
            AiReviewAgent aiReviewAgent,
            FindingBuilder findingBuilder,
            FindingVerifier findingVerifier
    ) {
        this.riskRuleEngine = riskRuleEngine;
        this.ragRetriever = ragRetriever;
        this.evidenceCardService = evidenceCardService;
        this.aiReviewAgent = aiReviewAgent;
        this.findingBuilder = findingBuilder;
        this.findingVerifier = findingVerifier;
    }

    public ReviewAgentLoopResult run(PullRequestRecord pullRequest) {
        return run(pullRequest, status -> {});
    }

    public ReviewAgentLoopResult run(PullRequestRecord pullRequest, Consumer<ReviewRunStatus> onStatus) {
        List<ToolCallRecord> toolCalls = new ArrayList<>();

        onStatus.accept(ReviewRunStatus.COLLECTING);
        runTool(
                toolCalls,
                "collect_pr_context",
                "PR #%d from %s to %s".formatted(
                        pullRequest.number(),
                        pullRequest.headBranch(),
                        pullRequest.baseBranch()
                ),
                () -> pullRequest,
                pr -> "PR #%d loaded with %d changed files at %s".formatted(
                        pr.number(),
                        pr.changedFiles().size(),
                        pr.headSha()
                )
        );

        onStatus.accept(ReviewRunStatus.INDEXING);
        onStatus.accept(ReviewRunStatus.EXECUTING_CHECKS);
        RiskAssessment assessment = runTool(
                toolCalls,
                "run_static_risk_rules",
                "Evaluate %d changed files and CI=%s".formatted(
                        pullRequest.changedFiles().size(),
                        pullRequest.ciPassed()
                ),
                () -> riskRuleEngine.assess(toRiskInput(pullRequest)),
                result -> "%s risk with score %d and %d rule hits".formatted(
                        result.riskLevel(),
                        result.riskScore(),
                        result.ruleHits().size()
                )
        );

        onStatus.accept(ReviewRunStatus.RETRIEVING);
        List<EvidenceCard> evidenceCards = runTool(
                toolCalls,
                "retrieve_evidence",
                "Retrieve evidence for PR #%d".formatted(pullRequest.number()),
                () -> {
                    List<EvidenceCard> cards = ragRetriever.retrieveFor(pullRequest);
                    evidenceCardService.saveAll(cards);
                    return cards;
                },
                cards -> "%d evidence cards retrieved".formatted(cards.size())
        );

        onStatus.accept(ReviewRunStatus.ANALYZING);
        AiReviewResult aiAnalysis = runTool(
                toolCalls,
                "call_llm_reviewer",
                "Review PR #%d with %d rule hits and %d evidence cards".formatted(
                        pullRequest.number(),
                        assessment.ruleHits().size(),
                        evidenceCards.size()
                ),
                () -> aiReviewAgent.review(new AiReviewContext(
                        pullRequest,
                        assessment,
                        evidenceCards
                )),
                result -> "%s produced %d suggested tests".formatted(
                        result.modelName(),
                        result.suggestedTests().size()
                )
        );

        onStatus.accept(ReviewRunStatus.VERIFYING);
        FindingVerificationResult verification = runTool(
                toolCalls,
                "verify_findings",
                "Verify candidate findings for PR #%d".formatted(pullRequest.number()),
                () -> {
                    List<UUID> referencedEvidenceIds = aiAnalysis.referencedEvidenceIds().stream()
                            .map(UUID::fromString)
                            .toList();
                    var candidates = findingBuilder.buildCandidates(
                            pullRequest,
                            assessment,
                            aiAnalysis,
                            referencedEvidenceIds
                    );
                    Set<String> pullRequestFiles = pullRequest.changedFiles().stream()
                            .map(file -> file.filePath())
                            .collect(java.util.stream.Collectors.toSet());
                    return findingVerifier.verify(candidates, evidenceCards, pullRequestFiles);
                },
                result -> "%d verified findings, %d rejected".formatted(
                        result.verifiedFindings().size(),
                        result.rejectedFindings().size()
                )
        );

        ReviewRunStatus status = runTool(
                toolCalls,
                "build_review_report",
                "Build status from %s risk".formatted(assessment.riskLevel()),
                () -> toReviewStatus(assessment),
                result -> "Review status is %s".formatted(result)
        );

        return new ReviewAgentLoopResult(
                assessment,
                status,
                evidenceCards,
                aiAnalysis,
                verification.verifiedFindings(),
                verification.rejectedFindings(),
                new AgentTrace(UUID.randomUUID(), List.copyOf(toolCalls))
        );
    }

    private <T> T runTool(
            List<ToolCallRecord> toolCalls,
            String toolName,
            String inputSummary,
            Supplier<T> operation,
            Function<T, String> outputSummary
    ) {
        long started = System.nanoTime();
        try {
            T result = operation.get();
            toolCalls.add(new ToolCallRecord(
                    toolCalls.size(),
                    toolName,
                    "success",
                    inputSummary,
                    outputSummary.apply(result),
                    elapsedMs(started)
            ));
            return result;
        } catch (RuntimeException exception) {
            toolCalls.add(new ToolCallRecord(
                    toolCalls.size(),
                    toolName,
                    "failure",
                    inputSummary,
                    exception.getMessage() == null ? exception.getClass().getSimpleName() : exception.getMessage(),
                    elapsedMs(started)
            ));
            throw exception;
        }
    }

    private long elapsedMs(long started) {
        return Math.max(0, (System.nanoTime() - started) / 1_000_000);
    }

    private ReviewRunStatus toReviewStatus(RiskAssessment assessment) {
        return assessment.riskLevel() == RiskLevel.HIGH || assessment.riskLevel() == RiskLevel.CRITICAL
                ? ReviewRunStatus.WAITING_HUMAN
                : ReviewRunStatus.DONE;
    }

    private RiskAssessmentInput toRiskInput(PullRequestRecord pullRequest) {
        List<ChangedFileRiskInput> changedFiles = pullRequest.changedFiles().stream()
                .map(file -> new ChangedFileRiskInput(
                        file.filePath(),
                        file.changeType(),
                        file.additions(),
                        file.deletions()
                ))
                .toList();

        return new RiskAssessmentInput(
                pullRequest.description(),
                changedFiles,
                pullRequest.ciPassed()
        );
    }
}
