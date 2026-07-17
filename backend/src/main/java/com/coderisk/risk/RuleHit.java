package com.coderisk.risk;

import com.fasterxml.jackson.annotation.JsonProperty;

public record RuleHit(
        @JsonProperty("rule_id") String ruleId,
        String title,
        int score,
        String reason
) {
}
