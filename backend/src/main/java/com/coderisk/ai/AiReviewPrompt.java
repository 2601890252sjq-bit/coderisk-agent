package com.coderisk.ai;

import com.coderisk.rag.EvidenceCard;
import com.coderisk.risk.RuleHit;
import com.coderisk.vcs.VcsChangedFile;

import java.util.stream.Collectors;

public record AiReviewPrompt(
        String promptVersion,
        AiReviewContext context
) {
    public static AiReviewPrompt from(AiReviewContext context) {
        return new AiReviewPrompt("ai-review-agent-v1", context);
    }

    public String render() {
        String files = context.pullRequest().changedFiles().stream()
                .map(this::renderFile)
                .collect(Collectors.joining("\n"));
        String rules = context.riskAssessment().ruleHits().stream()
                .map(this::renderRule)
                .collect(Collectors.joining("\n"));
        String evidence = context.evidenceCards().stream()
                .map(this::renderEvidence)
                .collect(Collectors.joining("\n"));

        return """
                You are CodeRisk Agent, an AI reviewer for pull request risk.
                Return strict JSON matching this schema:
                {
                  "model_provider": "string",
                  "model_name": "string",
                  "prompt_version": "string",
                  "conclusion": "string",
                  "risk_rationale": "string",
                  "recommended_action": "string",
                  "suggested_tests": ["string"],
                  "referenced_evidence_ids": ["string"],
                  "confidence": 0.0
                }

                Pull request:
                number: #%s
                title: %s
                description: %s
                ci_passed: %s

                Changed files:
                %s

                Rule hits:
                %s

                Evidence cards:
                %s
                """.formatted(
                context.pullRequest().number(),
                context.pullRequest().title(),
                context.pullRequest().description(),
                context.pullRequest().ciPassed(),
                files,
                rules,
                evidence
        );
    }

    private String renderFile(VcsChangedFile file) {
        return "- %s (%s, +%d/-%d)".formatted(
                file.filePath(),
                file.changeType(),
                file.additions(),
                file.deletions()
        );
    }

    private String renderRule(RuleHit hit) {
        return "- %s: %s (+%d) %s".formatted(
                hit.ruleId(),
                hit.title(),
                hit.score(),
                hit.reason()
        );
    }

    private String renderEvidence(EvidenceCard card) {
        return "- %s %s:%d-%d %s".formatted(
                card.id(),
                card.filePath(),
                card.lineStart(),
                card.lineEnd(),
                card.summary()
        );
    }
}
