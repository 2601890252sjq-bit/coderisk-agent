package com.coderisk.ai.springai;

import com.coderisk.ai.AiReviewContext;
import com.coderisk.ai.AiReviewPrompt;
import com.coderisk.ai.AiReviewResult;
import com.coderisk.ai.LlmClient;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnBean(ChatClient.class)
public class SpringAiLlmClient implements LlmClient {
    private final ChatClient reviewChatClient;

    public SpringAiLlmClient(ChatClient reviewChatClient) {
        this.reviewChatClient = reviewChatClient;
    }

    @Override
    public AiReviewResult complete(AiReviewPrompt prompt) {
        AiReviewContext context = prompt.context();
        ReviewToolContext.set(context);
        try {
            return reviewChatClient.prompt()
                    .user(prompt.render())
                    .call()
                    .entity(AiReviewResult.class);
        } finally {
            ReviewToolContext.clear();
        }
    }
}
