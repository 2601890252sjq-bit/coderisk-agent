package com.coderisk.agent;

import com.coderisk.finding.FindingRecord;
import com.coderisk.finding.RejectedFindingRecord;

import java.util.List;

public record FindingVerificationResult(
        List<FindingRecord> verifiedFindings,
        List<RejectedFindingRecord> rejectedFindings
) {
}
