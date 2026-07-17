package com.coderisk.ai.springai;

import com.coderisk.config.RagProperties;
import com.coderisk.rag.VectorMath;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.Embedding;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;

@Component
@Primary
@ConditionalOnProperty(prefix = "coderisk.ai", name = "provider", havingValue = "deterministic")
public class DeterministicEmbeddingModel implements EmbeddingModel {
    private final int dimensions;

    public DeterministicEmbeddingModel(RagProperties ragProperties) {
        this.dimensions = ragProperties.embedding().dimensions();
    }

    @Override
    public EmbeddingResponse call(EmbeddingRequest request) {
        List<Embedding> embeddings = request.getInstructions().stream()
                .map(this::embedText)
                .map(values -> new Embedding(values, null))
                .toList();
        return new EmbeddingResponse(embeddings);
    }

    @Override
    public float[] embed(Document document) {
        return embedText(document.getText());
    }

    private float[] embedText(String text) {
        byte[] digest = sha256(text == null ? "" : text);
        float[] vector = new float[dimensions];
        for (int index = 0; index < dimensions; index++) {
            int value = digest[index % digest.length] & 0xFF;
            vector[index] = (value / 255.0f) * 2.0f - 1.0f;
        }
        return VectorMath.normalize(vector);
    }

    private byte[] sha256(String text) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return digest.digest(text.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable.", exception);
        }
    }
}
