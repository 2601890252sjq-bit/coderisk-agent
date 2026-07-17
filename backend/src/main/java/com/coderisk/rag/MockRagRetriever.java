package com.coderisk.rag;

import com.coderisk.pullrequest.PullRequestRecord;
import com.coderisk.vcs.VcsChangedFile;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Component
@ConditionalOnProperty(prefix = "coderisk.rag", name = "provider", havingValue = "mock")
public class MockRagRetriever implements RagRetriever {
    @Override
    public List<EvidenceCard> retrieveFor(PullRequestRecord pullRequest) {
        boolean touchesRefundFlow = pullRequest.changedFiles().stream()
                .map(VcsChangedFile::filePath)
                .map(path -> path.toLowerCase(Locale.ROOT))
                .anyMatch(path -> path.contains("payment") || path.contains("refund"));

        if (!touchesRefundFlow) {
            return List.of();
        }

        List<EvidenceCard> evidence = new ArrayList<>();
        evidence.add(new EvidenceCard(
                UUID.randomUUID(),
                "doc",
                "Payment refund business rules",
                "docs/payment-refund.md",
                12,
                24,
                "Refunds must pass APPROVED before SETTLED.",
                0.92,
                "PR changed refund state transition logic."
        ));
        evidence.add(new EvidenceCard(
                UUID.randomUUID(),
                "code",
                "Refund service transition logic",
                "src/payment/RefundService.java",
                40,
                58,
                "The PR modifies refund state transition handling.",
                0.88,
                "Changed file is the core refund service."
        ));
        evidence.add(new EvidenceCard(
                UUID.randomUUID(),
                "test",
                "Refund service regression tests",
                "src/test/java/shop/payment/RefundServiceTest.java",
                1,
                80,
                "Refund transition regression tests were deleted.",
                0.84,
                "Changed file removes refund-related test coverage."
        ));

        return List.copyOf(evidence);
    }
}
