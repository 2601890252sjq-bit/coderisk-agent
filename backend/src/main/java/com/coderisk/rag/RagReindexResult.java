package com.coderisk.rag;

import com.fasterxml.jackson.annotation.JsonProperty;

public record RagReindexResult(
        @JsonProperty("indexed_chunks") int indexedChunks
) {
}
