package com.coderisk.finding;

import com.coderisk.ai.AiReviewResult;
import com.coderisk.pullrequest.PullRequestRecord;
import com.coderisk.review.RiskLevel;
import com.coderisk.risk.RiskAssessment;
import com.coderisk.risk.RuleHit;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Component
public class FindingBuilder {
    public List<CandidateFinding> buildCandidates(
            PullRequestRecord pullRequest,
            RiskAssessment assessment,
            AiReviewResult aiAnalysis,
            List<UUID> evidenceIds
    ) {
        List<CandidateFinding> candidates = new ArrayList<>();
        List<String> changedFiles = pullRequest.changedFiles().stream()
                .map(file -> file.filePath())
                .toList();

        candidates.add(new CandidateFinding(
                UUID.randomUUID(),
                deriveTitle(aiAnalysis.conclusion()),
                mapAiSeverity(assessment.riskLevel()),
                FindingCategory.CORRECTNESS,
                aiAnalysis.conclusion(),
                aiAnalysis.recommendedAction(),
                aiAnalysis.confidence(),
                evidenceIds,
                changedFiles
        ));

        for (RuleHit hit : assessment.ruleHits()) {
            candidates.add(new CandidateFinding(
                    UUID.randomUUID(),
                    hit.title(),
                    mapRuleSeverity(hit),
                    mapRuleCategory(hit.ruleId()),
                    hit.reason(),
                    deriveRuleRecommendation(hit),
                    0.75,
                    List.of(),
                    changedFiles
            ));
        }

        return candidates;
    }

    private String deriveTitle(String conclusion) {
        if (conclusion == null || conclusion.isBlank()) {
            return "Review finding";
        }
        return conclusion.length() <= 120 ? conclusion : conclusion.substring(0, 117) + "...";
    }

    private RiskLevel mapAiSeverity(RiskLevel overallRisk) {
        return overallRisk == RiskLevel.CRITICAL ? RiskLevel.CRITICAL : RiskLevel.HIGH;
    }

    private RiskLevel mapRuleSeverity(RuleHit hit) {
        if (hit.score() >= 3) {
            return RiskLevel.MEDIUM;
        }
        return RiskLevel.LOW;
    }

    private FindingCategory mapRuleCategory(String ruleId) {
        String normalized = ruleId.toLowerCase(Locale.ROOT);
        if (normalized.contains("test")) {
            return FindingCategory.TEST;
        }
        if (normalized.contains("ci")) {
            return FindingCategory.TEST;
        }
        if (normalized.contains("description")) {
            return FindingCategory.DOCUMENTATION;
        }
        return FindingCategory.MAINTAINABILITY;
    }

    private String deriveRuleRecommendation(RuleHit hit) {
        return switch (hit.ruleId()) {
            case "high-risk-module" -> "Review the high-risk module change with a domain owner before merge.";
            case "test-file-deleted" -> "Restore or replace deleted test coverage before merge.";
            case "ci-failed" -> "Fix failing CI checks before requesting another review.";
            case "large-diff" -> "Split the PR or add focused review notes for the large diff.";
            case "pr-description-empty" -> "Add a PR description that explains intent and rollout risk.";
            default -> "Address the flagged rule before merge.";
        };
    }
}
