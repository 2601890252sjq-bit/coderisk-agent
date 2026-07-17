package com.coderisk.rag;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

public record EvidenceCard(
        UUID id,
        @JsonProperty("source_type") String sourceType,
        @JsonProperty("source_title") String sourceTitle,
        @JsonProperty("file_path") String filePath,
        @JsonProperty("line_start") int lineStart,
        @JsonProperty("line_end") int lineEnd,
        String summary,
        double confidence,
        @JsonProperty("retrieval_reason") String retrievalReason
) {
}
