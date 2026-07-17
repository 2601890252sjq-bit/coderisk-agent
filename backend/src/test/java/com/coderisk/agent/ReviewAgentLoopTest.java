package com.coderisk.agent;

import com.coderisk.ai.AiReviewAgent;
import com.coderisk.ai.springai.DeterministicChatModel;
import com.coderisk.ai.springai.SpringAiLlmClient;
import com.coderisk.pullrequest.PullRequestRecord;
import com.coderisk.finding.FindingBuilder;
import com.coderisk.rag.EvidenceCardService;
import com.coderisk.rag.MockRagRetriever;
import com.coderisk.risk.RiskRuleEngine;
import com.coderisk.review.ReviewRunStatus;
import com.coderisk.review.RiskLevel;
import com.coderisk.vcs.VcsChangedFile;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class ReviewAgentLoopTest {

    @Test
    void runsReviewToolsInOrderAndRecordsTrace() {
        ObjectMapper objectMapper = new ObjectMapper();
        ChatClient chatClient = ChatClient.builder(new DeterministicChatModel(objectMapper)).build();
        ReviewAgentLoop loop = new ReviewAgentLoop(
                new RiskRuleEngine(),
                new MockRagRetriever(),
                mock(EvidenceCardService.class),
                new AiReviewAgent(new SpringAiLlmClient(chatClient)),
                new FindingBuilder(),
                new FindingVerifier()
        );

        ReviewAgentLoopResult result = loop.run(paymentRefundPullRequest());

        assertThat(result.riskAssessment().riskLevel()).isEqualTo(RiskLevel.CRITICAL);
        assertThat(result.reviewStatus()).isEqualTo(ReviewRunStatus.WAITING_HUMAN);
        assertThat(result.evidenceCards()).hasSize(3);
        assertThat(result.verifiedFindings()).isNotEmpty();
        assertThat(result.aiAnalysis().modelName()).isEqualTo("deterministic-risk-reviewer-v1");
        assertThat(result.agentTrace().toolCalls())
                .extracting(ToolCallRecord::toolName)
                .containsExactly(
                        "collect_pr_context",
                        "run_static_risk_rules",
                        "retrieve_evidence",
                        "call_llm_reviewer",
                        "verify_findings",
                        "build_review_report"
                );
        assertThat(result.agentTrace().toolCalls())
                .allSatisfy(call -> {
                    assertThat(call.status()).isEqualTo("success");
                    assertThat(call.inputSummary()).isNotBlank();
                    assertThat(call.outputSummary()).isNotBlank();
                    assertThat(call.durationMs()).isGreaterThanOrEqualTo(0);
                });
    }

    private PullRequestRecord paymentRefundPullRequest() {
        return new PullRequestRecord(
                UUID.randomUUID(),
                UUID.randomUUID(),
                42,
                "Change refund state transition",
                "",
                "dev-a",
                "main",
                "feature/refund-state",
                "mock-base",
                "mock-head-payment",
                false,
                List.of(
                        new VcsChangedFile(
                                "src/payment/RefundService.java",
                                "modified",
                                120,
                                30,
                                "@@ refund state transition @@"
                        ),
                        new VcsChangedFile(
                                "src/test/java/shop/payment/RefundServiceTest.java",
                                "deleted",
                                0,
                                80,
                                "@@ deleted refund tests @@"
                        )
                )
        );
    }
}
