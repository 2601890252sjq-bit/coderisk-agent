package com.coderisk.ai;

import com.coderisk.pullrequest.PullRequestRecord;
import com.coderisk.rag.EvidenceCard;
import com.coderisk.risk.RiskAssessment;

import java.util.List;

public record AiReviewContext(
        PullRequestRecord pullRequest,
        RiskAssessment riskAssessment,
        List<EvidenceCard> evidenceCards
) {
}
