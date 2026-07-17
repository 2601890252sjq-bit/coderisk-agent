package com.coderisk.ai;

import com.coderisk.ai.springai.DeterministicChatModel;
import com.coderisk.ai.springai.SpringAiLlmClient;
import com.coderisk.pullrequest.PullRequestRecord;
import com.coderisk.rag.EvidenceCard;
import com.coderisk.risk.RiskAssessment;
import com.coderisk.risk.RuleHit;
import com.coderisk.review.RiskLevel;
import com.coderisk.vcs.VcsChangedFile;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class SpringAiLlmClientTest {

    @Test
    void parsesStructuredReviewResultFromChatClient() {
        ObjectMapper objectMapper = new ObjectMapper();
        ChatClient chatClient = ChatClient.builder(new DeterministicChatModel(objectMapper)).build();
        SpringAiLlmClient client = new SpringAiLlmClient(chatClient);

        AiReviewResult result = client.complete(AiReviewPrompt.from(reviewContext()));

        assertThat(result.modelProvider()).isEqualTo("spring-ai");
        assertThat(result.modelName()).isEqualTo("deterministic-risk-reviewer-v1");
        assertThat(result.conclusion()).contains("refund state transition");
        assertThat(result.recommendedAction()).isEqualTo("Require human approval before merge.");
        assertThat(result.suggestedTests()).anyMatch(test -> test.contains("refund transition"));
        assertThat(result.referencedEvidenceIds()).isNotEmpty();
        assertThat(result.confidence()).isGreaterThan(0.8);
    }

    private AiReviewContext reviewContext() {
        return new AiReviewContext(
                new PullRequestRecord(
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
                        List.of(new VcsChangedFile(
                                "src/payment/RefundService.java",
                                "modified",
                                120,
                                30,
                                "@@ refund state transition @@"
                        ))
                ),
                new RiskAssessment(
                        9,
                        RiskLevel.CRITICAL,
                        List.of(new RuleHit(
                                "high-risk-module",
                                "High-risk module changed",
                                3,
                                "Payment module changes can affect money movement."
                        ))
                ),
                List.of(new EvidenceCard(
                        UUID.fromString("00000000-0000-0000-0000-000000000001"),
                        "doc",
                        "Payment refund business rules",
                        "docs/payment-refund.md",
                        12,
                        24,
                        "Refunds must pass APPROVED before SETTLED.",
                        0.92,
                        "PR changed refund state transition logic."
                ))
        );
    }
}
