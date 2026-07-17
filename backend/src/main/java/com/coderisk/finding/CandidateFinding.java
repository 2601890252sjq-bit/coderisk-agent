package com.coderisk.finding;

import com.coderisk.review.RiskLevel;

import java.util.List;
import java.util.UUID;

public record CandidateFinding(
        UUID id,
        String title,
        RiskLevel severity,
        FindingCategory category,
        String description,
        String recommendation,
        double confidence,
        List<UUID> evidenceIds,
        List<String> affectedFiles
) {
}
