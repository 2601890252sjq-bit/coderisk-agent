package com.coderisk.rag;

import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DemoRagCorpus {
    public List<CorpusDocument> documents() {
        return List.of(
                new CorpusDocument(
                        "doc",
                        "Payment refund business rules",
                        "docs/payment-refund.md",
                        """
                                # Payment Refund Rules

                                ## State machine
                                Refunds must pass APPROVED before SETTLED.
                                Direct transitions from PENDING to SETTLED are forbidden in production.

                                ## Audit
                                Every refund state change must emit an audit event with actor and reason.
                                """
                ),
                new CorpusDocument(
                        "code",
                        "Refund service transition logic",
                        "src/payment/RefundService.java",
                        """
                                public class RefundService {
                                    public void transition(Refund refund, RefundState nextState) {
                                        if (nextState == RefundState.SETTLED && refund.getState() != RefundState.APPROVED) {
                                            throw new IllegalStateException("Refunds must pass APPROVED before SETTLED.");
                                        }
                                        refund.setState(nextState);
                                    }
                                }
                                """
                ),
                new CorpusDocument(
                        "test",
                        "Refund service regression tests",
                        "src/test/java/shop/payment/RefundServiceTest.java",
                        """
                                class RefundServiceTest {
                                    @Test
                                    void rejectsPendingToSettledTransition() {
                                        assertThrows(IllegalStateException.class, () ->
                                                service.transition(pendingRefund(), RefundState.SETTLED));
                                    }

                                    @Test
                                    void allowsApprovedToSettledTransition() {
                                        service.transition(approvedRefund(), RefundState.SETTLED);
                                    }
                                }
                                """
                ),
                new CorpusDocument(
                        "doc",
                        "Payment architecture overview",
                        "docs/payment-architecture.md",
                        """
                                # Payment Architecture

                                Payment, refund, and settlement modules share the order aggregate.
                                Critical payment paths require human approval before merge.
                                """
                )
        );
    }

    public record CorpusDocument(
            String sourceType,
            String sourceTitle,
            String filePath,
            String content
    ) {
    }
}
