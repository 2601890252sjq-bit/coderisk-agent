package com.coderisk.rag;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

public record RagQueryRequest(
        @NotBlank String query,
        @JsonProperty("top_k") Integer topK
) {
}
