package com.coderisk.rag;

import com.coderisk.persistence.EvidenceCardJdbcStore;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.UUID;

@Service
public class EvidenceCardService {
    private final EvidenceCardJdbcStore evidenceCardStore;

    public EvidenceCardService(EvidenceCardJdbcStore evidenceCardStore) {
        this.evidenceCardStore = evidenceCardStore;
    }

    public void saveAll(Collection<EvidenceCard> cards) {
        evidenceCardStore.saveAll(cards);
    }

    public EvidenceCard get(UUID id) {
        return evidenceCardStore.get(id);
    }
}
