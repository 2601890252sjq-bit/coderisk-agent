package com.coderisk.rag;

import com.coderisk.ai.springai.DeterministicEmbeddingModel;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class DeterministicEmbeddingModelTest {
    @Test
    void producesDeterministicNormalizedVectors() {
        DeterministicEmbeddingModel model = new DeterministicEmbeddingModel(new com.coderisk.config.RagProperties(
                "spring-ai",
                new com.coderisk.config.RagProperties.Embedding("spring-ai", 384),
                5,
                0.7,
                0.3
        ));

        float[] first = model.embed(new org.springframework.ai.document.Document("refund state transition"));
        float[] second = model.embed(new org.springframework.ai.document.Document("refund state transition"));
        float[] different = model.embed(new org.springframework.ai.document.Document("unrelated query"));

        assertThat(first).hasSize(384);
        assertThat(first).containsExactly(second);
        assertThat(first).isNotEqualTo(different);
        assertThat(VectorMath.cosineSimilarity(first, second)).isCloseTo(1.0, within(1e-6));
    }
}
