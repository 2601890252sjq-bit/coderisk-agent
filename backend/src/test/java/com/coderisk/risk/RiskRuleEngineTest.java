package com.coderisk.risk;

import com.coderisk.review.RiskLevel;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RiskRuleEngineTest {

    private final RiskRuleEngine engine = new RiskRuleEngine();

    @Test
    void scoresHighRiskPaymentChangeWithFailedCiAndEmptyDescription() {
        RiskAssessment assessment = engine.assess(new RiskAssessmentInput(
                "",
                List.of(
                        new ChangedFileRiskInput("src/payment/RefundService.java", "modified", 120, 30),
                        new ChangedFileRiskInput("src/test/java/shop/payment/RefundServiceTest.java", "deleted", 0, 80)
                ),
                false
        ));

        assertThat(assessment.riskScore()).isEqualTo(9);
        assertThat(assessment.riskLevel()).isEqualTo(RiskLevel.CRITICAL);
        assertThat(assessment.ruleHits())
                .extracting(RuleHit::ruleId)
                .contains(
                        "high-risk-module",
                        "test-file-deleted",
                        "ci-failed",
                        "pr-description-empty"
                );
    }

    @Test
    void scoresLargeReadmeChangeAsLowRiskWhenNoOtherSignalExists() {
        RiskAssessment assessment = engine.assess(new RiskAssessmentInput(
                "Update documentation for setup",
                List.of(new ChangedFileRiskInput("README.md", "modified", 420, 120)),
                true
        ));

        assertThat(assessment.riskScore()).isEqualTo(1);
        assertThat(assessment.riskLevel()).isEqualTo(RiskLevel.LOW);
        assertThat(assessment.ruleHits())
                .extracting(RuleHit::ruleId)
                .containsExactly("large-diff");
    }
}
