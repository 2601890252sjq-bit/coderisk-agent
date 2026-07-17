package com.coderisk.risk;

import com.coderisk.review.RiskLevel;

import java.util.List;

public record RiskAssessment(
        int riskScore,
        RiskLevel riskLevel,
        List<RuleHit> ruleHits
) {
}
