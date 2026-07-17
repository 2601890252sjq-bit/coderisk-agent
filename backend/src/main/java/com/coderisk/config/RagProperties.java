package com.coderisk.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "coderisk.rag")
public record RagProperties(
        String provider,
        Embedding embedding,
        int topK,
        double vectorWeight,
        double keywordWeight
) {
    public RagProperties {
        if (topK <= 0) {
            topK = 5;
        }
        if (vectorWeight <= 0) {
            vectorWeight = 0.7;
        }
        if (keywordWeight <= 0) {
            keywordWeight = 0.3;
        }
    }

    public record Embedding(String provider, int dimensions) {
        public Embedding {
            if (dimensions <= 0) {
                dimensions = 384;
            }
        }
    }
}
