package com.coderisk.ai.springai;

import com.coderisk.rag.EvidenceCard;
import com.coderisk.rag.RagRetriever;
import com.coderisk.risk.ChangedFileRiskInput;
import com.coderisk.risk.RiskAssessment;
import com.coderisk.risk.RiskAssessmentInput;
import com.coderisk.risk.RiskRuleEngine;
import com.coderisk.vcs.VcsChangedFile;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
public class ReviewAgentTools {
    private final RiskRuleEngine riskRuleEngine;
    private final RagRetriever ragRetriever;

    public ReviewAgentTools(RiskRuleEngine riskRuleEngine, RagRetriever ragRetriever) {
        this.riskRuleEngine = riskRuleEngine;
        this.ragRetriever = ragRetriever;
    }

    @Tool(description = "Run deterministic static risk rules against the current pull request changed files and CI status.")
    public String runStaticRiskRules() {
        var pullRequest = ReviewToolContext.requirePullRequest();
        RiskAssessment assessment = riskRuleEngine.assess(new RiskAssessmentInput(
                pullRequest.description(),
                pullRequest.changedFiles().stream()
                        .map(file -> new ChangedFileRiskInput(
                                file.filePath(),
                                file.changeType(),
                                file.additions(),
                                file.deletions()
                        ))
                        .toList(),
                pullRequest.ciPassed()
        ));
        String hits = assessment.ruleHits().stream()
                .map(hit -> hit.ruleId() + ": " + hit.title() + " (+" + hit.score() + ")")
                .collect(Collectors.joining("\n"));
        return """
                risk_level=%s
                risk_score=%d
                rule_hits:
                %s
                """.formatted(
                assessment.riskLevel(),
                assessment.riskScore(),
                hits.isBlank() ? "(none)" : hits
        );
    }

    @Tool(description = "Retrieve evidence cards from the repository knowledge base for the current pull request.")
    public String retrieveEvidence() {
        var pullRequest = ReviewToolContext.requirePullRequest();
        List<EvidenceCard> cards = ragRetriever.retrieveFor(pullRequest);
        if (cards.isEmpty()) {
            return "No evidence cards retrieved.";
        }
        return cards.stream()
                .map(card -> """
                        - id=%s
                          type=%s
                          title=%s
                          path=%s:%d-%d
                          summary=%s
                          confidence=%.2f
                        """.formatted(
                        card.id(),
                        card.sourceType(),
                        card.sourceTitle(),
                        card.filePath(),
                        card.lineStart(),
                        card.lineEnd(),
                        card.summary(),
                        card.confidence()
                ))
                .collect(Collectors.joining("\n"));
    }

    @Tool(description = "List changed files in the current pull request with additions and deletions.")
    public String listChangedFiles() {
        return ReviewToolContext.requirePullRequest().changedFiles().stream()
                .map(this::renderFile)
                .collect(Collectors.joining("\n"));
    }

    @Tool(description = "Summarize pull request metadata such as title, description, branches, and CI status.")
    public String summarizePullRequest() {
        var pullRequest = ReviewToolContext.requirePullRequest();
        return """
                number=%d
                title=%s
                description=%s
                base_branch=%s
                head_branch=%s
                ci_passed=%s
                """.formatted(
                pullRequest.number(),
                pullRequest.title(),
                pullRequest.description() == null ? "" : pullRequest.description(),
                pullRequest.baseBranch(),
                pullRequest.headBranch(),
                pullRequest.ciPassed()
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
}
