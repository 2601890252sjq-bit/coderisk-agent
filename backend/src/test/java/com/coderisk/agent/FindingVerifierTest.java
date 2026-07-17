package com.coderisk.agent;

import com.coderisk.finding.CandidateFinding;
import com.coderisk.finding.FindingCategory;
import com.coderisk.rag.EvidenceCard;
import com.coderisk.review.RiskLevel;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class FindingVerifierTest {

    private final FindingVerifier verifier = new FindingVerifier();

    @Test
    void acceptsHighSeverityFindingWithValidEvidence() {
        UUID evidenceId = UUID.randomUUID();
        EvidenceCard evidence = evidenceCard(evidenceId, "code");

        var result = verifier.verify(
                List.of(candidate(
                        UUID.randomUUID(),
                        RiskLevel.CRITICAL,
                        "Fix refund guard",
                        "Add a guard and regression test.",
                        List.of(evidenceId),
                        List.of("src/payment/RefundService.java"),
                        0.88
                )),
                List.of(evidence),
                Set.of("src/payment/RefundService.java")
        );

        assertThat(result.verifiedFindings()).hasSize(1);
        assertThat(result.rejectedFindings()).isEmpty();
    }

    @Test
    void rejectsHighSeverityFindingWithoutEvidence() {
        var result = verifier.verify(
                List.of(candidate(
                        UUID.randomUUID(),
                        RiskLevel.HIGH,
                        "Dangerous change",
                        "Add a guard and regression test.",
                        List.of(),
                        List.of("src/payment/RefundService.java"),
                        0.9
                )),
                List.of(),
                Set.of("src/payment/RefundService.java")
        );

        assertThat(result.verifiedFindings()).isEmpty();
        assertThat(result.rejectedFindings()).hasSize(1);
        assertThat(result.rejectedFindings().get(0).rejectionReason())
                .contains("must reference at least one evidence card");
    }

    @Test
    void rejectsFindingWithDangerousRecommendation() {
        var result = verifier.verify(
                List.of(candidate(
                        UUID.randomUUID(),
                        RiskLevel.MEDIUM,
                        "Run cleanup",
                        "Please run rm -rf / before deploy",
                        List.of(),
                        List.of("src/payment/RefundService.java"),
                        0.5
                )),
                List.of(),
                Set.of("src/payment/RefundService.java")
        );

        assertThat(result.rejectedFindings()).hasSize(1);
        assertThat(result.rejectedFindings().get(0).rejectionReason())
                .contains("dangerous command");
    }

    private CandidateFinding candidate(
            UUID id,
            RiskLevel severity,
            String title,
            String recommendation,
            List<UUID> evidenceIds,
            List<String> affectedFiles,
            double confidence
    ) {
        return new CandidateFinding(
                id,
                title,
                severity,
                FindingCategory.CORRECTNESS,
                "Description for " + title,
                recommendation,
                confidence,
                evidenceIds,
                affectedFiles
        );
    }

    private EvidenceCard evidenceCard(UUID id, String sourceType) {
        return new EvidenceCard(
                id,
                sourceType,
                "Evidence",
                "src/payment/RefundService.java",
                10,
                20,
                "Evidence summary",
                0.9,
                "Matched payment change"
        );
    }
}
