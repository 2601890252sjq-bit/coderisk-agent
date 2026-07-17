package com.coderisk.ai;

import org.springframework.stereotype.Service;

@Service
public class AiReviewAgent {
    private final LlmClient llmClient;

    public AiReviewAgent(LlmClient llmClient) {
        this.llmClient = llmClient;
    }

    public AiReviewResult review(AiReviewContext context) {
        return llmClient.complete(AiReviewPrompt.from(context));
    }
}
