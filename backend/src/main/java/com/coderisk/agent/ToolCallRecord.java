package com.coderisk.agent;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ToolCallRecord(
        @JsonProperty("step_index") int stepIndex,
        @JsonProperty("tool_name") String toolName,
        String status,
        @JsonProperty("input_summary") String inputSummary,
        @JsonProperty("output_summary") String outputSummary,
        @JsonProperty("duration_ms") long durationMs
) {
}
