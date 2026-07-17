package com.coderisk.rag;

public record ChunkDraft(
        String sourceType,
        String sourceTitle,
        String filePath,
        int lineStart,
        int lineEnd,
        String content
) {
}
