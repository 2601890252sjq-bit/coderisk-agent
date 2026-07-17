package com.coderisk.rag;

public record ScoredRagChunk(
        RagChunkRecord chunk,
        double score
) {
}
