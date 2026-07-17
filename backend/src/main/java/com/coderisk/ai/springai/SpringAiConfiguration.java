package com.coderisk.ai.springai;

import com.coderisk.ai.springai.ReviewAgentTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration
public class SpringAiConfiguration {

    @Bean
    @ConditionalOnBean(ChatModel.class)
    public ChatClient reviewChatClient(ChatModel chatModel, ReviewAgentTools reviewAgentTools) {
        return ChatClient.builder(chatModel)
                .defaultSystem("""
                        You are CodeRisk Agent, an AI reviewer for pull request risk.
                        Use available tools when you need repository evidence or rule results.
                        Return structured review output for the requested schema.
                        """)
                .defaultTools(reviewAgentTools)
                .build();
    }

    @Bean
    @Primary
    @ConditionalOnProperty(prefix = "coderisk.rag", name = "vector-store", havingValue = "memory")
    public VectorStore memoryVectorStore(EmbeddingModel embeddingModel) {
        return SimpleVectorStore.builder(embeddingModel).build();
    }
}
