package com.coderisk.ai.springai;

import com.coderisk.rag.EvidenceCard;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.util.List;

@Component
@Primary
@ConditionalOnProperty(prefix = "coderisk.ai", name = "provider", havingValue = "deterministic")
public class DeterministicChatModel implements ChatModel {
    private final ObjectMapper objectMapper;

    public DeterministicChatModel(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public ChatResponse call(Prompt prompt) {
        return new ChatResponse(List.of(new Generation(new AssistantMessage(buildJson()))));
    }

    @Override
    public Flux<ChatResponse> stream(Prompt prompt) {
        return Flux.just(call(prompt));
    }

    private String buildJson() {
        List<String> evidenceIds = ReviewToolContext.require().evidenceCards().stream()
                .map(EvidenceCard::id)
                .map(String::valueOf)
                .toList();
        var result = new com.coderisk.ai.AiReviewResult(
                "spring-ai",
                "deterministic-risk-reviewer-v1",
                "ai-review-agent-v1",
                "This PR changes refund state transition logic in a critical payment path.",
                "Static rules flagged a critical payment change, failed CI, deleted test coverage, and missing PR description. Retrieved evidence says refunds must pass APPROVED before SETTLED.",
                "Require human approval before merge.",
                List.of(
                        "Add a refund transition regression test that verifies APPROVED is required before SETTLED.",
                        "Restore or replace deleted payment test coverage before publishing comments.",
                        "Run the payment refund test suite after CI is fixed."
                ),
                evidenceIds,
                0.88
        );
        try {
            return objectMapper.writeValueAsString(result);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to serialize deterministic AI review result.", exception);
        }
    }
}
