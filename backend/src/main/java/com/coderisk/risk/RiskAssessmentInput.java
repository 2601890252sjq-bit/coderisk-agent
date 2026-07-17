package com.coderisk.risk;

import java.util.List;

public record RiskAssessmentInput(
        String pullRequestDescription,
        List<ChangedFileRiskInput> changedFiles,
        boolean ciPassed
) {
}
