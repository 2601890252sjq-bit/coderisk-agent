package com.coderisk.agent;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.UUID;

public record AgentTrace(
        @JsonProperty("trace_id") UUID traceId,
        @JsonProperty("tool_calls") List<ToolCallRecord> toolCalls
) {
}
