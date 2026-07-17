package com.coderisk.review;

import com.coderisk.ai.AiReviewResult;
import com.coderisk.agent.AgentTrace;
import com.coderisk.rag.EvidenceCard;
import com.coderisk.finding.FindingRecord;
import com.coderisk.finding.RejectedFindingRecord;
import com.coderisk.risk.RuleHit;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.UUID;

public record ReviewRunReport(
        @JsonProperty("review_run_id") UUID reviewRunId,
        @JsonProperty("overall_risk_level") RiskLevel overallRiskLevel,
        @JsonProperty("risk_score") int riskScore,
        String summary,
        @JsonProperty("rule_hits") List<RuleHit> ruleHits,
        @JsonProperty("evidence_cards") List<EvidenceCard> evidenceCards,
        List<FindingRecord> findings,
        @JsonProperty("rejected_findings") List<RejectedFindingRecord> rejectedFindings,
        @JsonProperty("ai_analysis") AiReviewResult aiAnalysis,
        @JsonProperty("agent_trace") AgentTrace agentTrace
) {
}
