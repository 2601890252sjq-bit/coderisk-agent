package com.coderisk.ai;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record AiReviewResult(
        @JsonProperty("model_provider") String modelProvider,
        @JsonProperty("model_name") String modelName,
        @JsonProperty("prompt_version") String promptVersion,
        String conclusion,
        @JsonProperty("risk_rationale") String riskRationale,
        @JsonProperty("recommended_action") String recommendedAction,
        @JsonProperty("suggested_tests") List<String> suggestedTests,
        @JsonProperty("referenced_evidence_ids") List<String> referencedEvidenceIds,
        double confidence
) {
}
