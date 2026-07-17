package com.coderisk.agent;

import com.coderisk.ai.AiReviewResult;
import com.coderisk.finding.FindingRecord;
import com.coderisk.finding.RejectedFindingRecord;
import com.coderisk.rag.EvidenceCard;
import com.coderisk.risk.RiskAssessment;
import com.coderisk.review.ReviewRunStatus;

import java.util.List;

public record ReviewAgentLoopResult(
        RiskAssessment riskAssessment,
        ReviewRunStatus reviewStatus,
        List<EvidenceCard> evidenceCards,
        AiReviewResult aiAnalysis,
        List<FindingRecord> verifiedFindings,
        List<RejectedFindingRecord> rejectedFindings,
        AgentTrace agentTrace
) {
}
