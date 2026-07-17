package com.coderisk.risk;

import com.coderisk.review.RiskLevel;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Component
public class RiskRuleEngine {
    private static final List<String> HIGH_RISK_MODULES = List.of(
            "auth",
            "payment",
            "order",
            "permission",
            "upload",
            "database"
    );

    public RiskAssessment assess(RiskAssessmentInput input) {
        List<RuleHit> hits = new ArrayList<>();

        if (touchesHighRiskModule(input.changedFiles())) {
            hits.add(new RuleHit("high-risk-module", "High-risk module changed", 3,
                    "Changed files touch auth, payment, order, permission, upload, or database modules."));
        }

        if (deletesTestFile(input.changedFiles())) {
            hits.add(new RuleHit("test-file-deleted", "Test file deleted", 2,
                    "A test file was deleted in this PR."));
        }

        if (!input.ciPassed()) {
            hits.add(new RuleHit("ci-failed", "CI failed", 3,
                    "The latest CI/check run status is failing."));
        }

        if (hasLargeDiff(input.changedFiles())) {
            hits.add(new RuleHit("large-diff", "Large diff", 1,
                    "The PR changes more than 500 lines."));
        }

        if (input.pullRequestDescription() == null || input.pullRequestDescription().isBlank()) {
            hits.add(new RuleHit("pr-description-empty", "PR description is empty", 1,
                    "The PR description is empty or only whitespace."));
        }

        int score = hits.stream().mapToInt(RuleHit::score).sum();
        return new RiskAssessment(score, RiskLevel.fromScore(score), List.copyOf(hits));
    }

    private boolean touchesHighRiskModule(List<ChangedFileRiskInput> changedFiles) {
        return changedFiles.stream()
                .map(file -> file.filePath().toLowerCase(Locale.ROOT))
                .anyMatch(path -> HIGH_RISK_MODULES.stream().anyMatch(path::contains));
    }

    private boolean deletesTestFile(List<ChangedFileRiskInput> changedFiles) {
        return changedFiles.stream()
                .anyMatch(file -> isTestPath(file.filePath()) && "deleted".equalsIgnoreCase(file.changeType()));
    }

    private boolean hasLargeDiff(List<ChangedFileRiskInput> changedFiles) {
        int totalChanges = changedFiles.stream().mapToInt(ChangedFileRiskInput::totalChanges).sum();
        return totalChanges > 500;
    }

    private boolean isTestPath(String filePath) {
        String path = filePath.toLowerCase(Locale.ROOT);
        return path.contains("/test/") || path.contains("\\test\\") || path.contains("test.");
    }
}
