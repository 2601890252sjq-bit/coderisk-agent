package com.coderisk.ai;

public interface LlmClient {
    AiReviewResult complete(AiReviewPrompt prompt);
}
