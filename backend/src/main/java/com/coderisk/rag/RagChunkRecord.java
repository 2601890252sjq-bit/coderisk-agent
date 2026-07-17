package com.coderisk.rag;

import java.time.Instant;
import java.util.UUID;

public record RagChunkRecord(
        UUID id,
        UUID repositoryId,
        String sourceType,
        String sourceTitle,
        String filePath,
        int lineStart,
        int lineEnd,
        String content,
        String contentHash,
        float[] embedding,
        Instant indexedAt
) {
}
