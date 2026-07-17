package com.coderisk.finding;

import com.coderisk.persistence.EvidenceCardJdbcStore;
import com.coderisk.persistence.FindingJdbcStore;
import com.coderisk.rag.EvidenceCard;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class FindingService {
    private final FindingJdbcStore findingStore;
    private final EvidenceCardJdbcStore evidenceCardStore;

    public FindingService(FindingJdbcStore findingStore, EvidenceCardJdbcStore evidenceCardStore) {
        this.findingStore = findingStore;
        this.evidenceCardStore = evidenceCardStore;
    }

    public void saveVerifiedFindings(UUID reviewRunId, List<FindingRecord> findings) {
        findingStore.saveAll(findings.stream().map(finding -> finding.withReviewRunId(reviewRunId)).toList());
    }

    public void saveRejectedFindings(UUID reviewRunId, List<RejectedFindingRecord> rejectedFindings) {
        findingStore.saveRejectedAll(
                rejectedFindings.stream().map(finding -> finding.withReviewRunId(reviewRunId)).toList()
        );
    }

    public List<FindingRecord> listByReviewRun(UUID reviewRunId) {
        return findingStore.listByReviewRun(reviewRunId);
    }

    public FindingDetail getDetail(UUID findingId) {
        FindingRecord finding = findingStore.get(findingId);
        List<EvidenceCard> evidence = finding.evidenceIds().stream()
                .map(evidenceCardStore::get)
                .toList();
        return FindingDetail.from(finding, evidence);
    }
}
