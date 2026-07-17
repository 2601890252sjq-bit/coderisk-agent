package com.coderisk.agent;

import com.coderisk.finding.CandidateFinding;
import com.coderisk.finding.FindingRecord;
import com.coderisk.finding.RejectedFindingRecord;
import com.coderisk.rag.EvidenceCard;
import com.coderisk.review.RiskLevel;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class FindingVerifier {
    private static final List<String> DANGEROUS_PATTERNS = List.of(
            "rm -rf",
            "curl | bash",
            "wget | sh",
            "drop database",
            "truncate table"
    );

    public FindingVerificationResult verify(
            List<CandidateFinding> candidates,
            List<EvidenceCard> evidenceCards,
            Set<String> pullRequestFiles
    ) {
        Map<UUID, EvidenceCard> evidenceById = evidenceCards.stream()
                .collect(Collectors.toMap(EvidenceCard::id, Function.identity()));

        List<FindingRecord> verified = new ArrayList<>();
        List<RejectedFindingRecord> rejected = new ArrayList<>();

        for (CandidateFinding candidate : candidates) {
            String rejectionReason = validate(candidate, evidenceById.keySet(), pullRequestFiles, evidenceById);
            if (rejectionReason == null) {
                verified.add(toVerifiedFinding(candidate));
            } else {
                rejected.add(toRejectedFinding(candidate, rejectionReason));
            }
        }

        return new FindingVerificationResult(verified, rejected);
    }

    private String validate(
            CandidateFinding candidate,
            Set<UUID> availableEvidenceIds,
            Set<String> pullRequestFiles,
            Map<UUID, EvidenceCard> evidenceById
    ) {
        if (requiresEvidence(candidate.severity()) && candidate.evidenceIds().isEmpty()) {
            return "HIGH/CRITICAL findings must reference at least one evidence card.";
        }

        for (UUID evidenceId : candidate.evidenceIds()) {
            if (!availableEvidenceIds.contains(evidenceId)) {
                return "Referenced evidence card does not exist: " + evidenceId;
            }
        }

        for (String affectedFile : candidate.affectedFiles()) {
            if (!pullRequestFiles.contains(affectedFile)) {
                return "Affected file is not part of the pull request: " + affectedFile;
            }
        }

        if (containsDangerousRecommendation(candidate.recommendation())) {
            return "Recommendation contains a dangerous command pattern.";
        }

        if (candidate.confidence() > 0.8 && !hasCodeOrTestEvidence(candidate.evidenceIds(), evidenceById)) {
            return "Findings with confidence above 0.8 require at least one code or test evidence card.";
        }

        return null;
    }

    private boolean requiresEvidence(RiskLevel severity) {
        return severity == RiskLevel.HIGH || severity == RiskLevel.CRITICAL;
    }

    private boolean hasCodeOrTestEvidence(List<UUID> evidenceIds, Map<UUID, EvidenceCard> evidenceById) {
        return evidenceIds.stream()
                .map(evidenceById::get)
                .anyMatch(card -> {
                    String sourceType = card.sourceType().toLowerCase(Locale.ROOT);
                    return sourceType.equals("code") || sourceType.equals("test");
                });
    }

    private boolean containsDangerousRecommendation(String recommendation) {
        if (recommendation == null || recommendation.isBlank()) {
            return false;
        }
        String normalized = recommendation.toLowerCase(Locale.ROOT);
        return DANGEROUS_PATTERNS.stream().anyMatch(normalized::contains);
    }

    private FindingRecord toVerifiedFinding(CandidateFinding candidate) {
        return new FindingRecord(
                candidate.id(),
                null,
                candidate.title(),
                candidate.severity(),
                candidate.category(),
                candidate.description(),
                candidate.recommendation(),
                candidate.confidence(),
                com.coderisk.finding.ApprovalStatus.PENDING,
                candidate.affectedFiles(),
                candidate.evidenceIds(),
                requiresHumanApproval(candidate.severity()),
                null,
                null,
                null,
                null
        );
    }

    private RejectedFindingRecord toRejectedFinding(
            CandidateFinding candidate,
            String rejectionReason
    ) {
        return new RejectedFindingRecord(
                UUID.randomUUID(),
                null,
                candidate.title(),
                candidate.severity(),
                candidate.category(),
                candidate.description(),
                candidate.recommendation(),
                candidate.confidence(),
                rejectionReason,
                candidate.affectedFiles(),
                candidate.evidenceIds()
        );
    }

    private boolean requiresHumanApproval(RiskLevel severity) {
        return severity == RiskLevel.HIGH || severity == RiskLevel.CRITICAL;
    }
}
