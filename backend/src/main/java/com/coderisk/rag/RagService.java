package com.coderisk.rag;

import com.coderisk.config.RagProperties;
import com.coderisk.pullrequest.PullRequestRecord;
import com.coderisk.rag.springai.SpringAiRagIndexService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class RagService {
    private final RagProperties ragProperties;
    private final RagRetriever ragRetriever;
    private final ObjectProvider<SpringAiRagIndexService> springAiRagIndexService;
    private final ObjectProvider<RagIndexService> hybridRagIndexService;

    public RagService(
            RagProperties ragProperties,
            RagRetriever ragRetriever,
            ObjectProvider<SpringAiRagIndexService> springAiRagIndexService,
            ObjectProvider<RagIndexService> hybridRagIndexService
    ) {
        this.ragProperties = ragProperties;
        this.ragRetriever = ragRetriever;
        this.springAiRagIndexService = springAiRagIndexService;
        this.hybridRagIndexService = hybridRagIndexService;
    }

    public RagReindexResult reindex(UUID repositoryId) {
        SpringAiRagIndexService springAi = springAiRagIndexService.getIfAvailable();
        if (springAi != null) {
            return new RagReindexResult(springAi.reindex(repositoryId));
        }
        return new RagReindexResult(hybridRagIndexService.getObject().reindex(repositoryId));
    }

    public List<EvidenceCard> query(UUID repositoryId, RagQueryRequest request) {
        int topK = request.topK() == null ? ragProperties.topK() : request.topK();
        PullRequestRecord syntheticPullRequest = new PullRequestRecord(
                UUID.randomUUID(),
                repositoryId,
                0,
                request.query(),
                request.query(),
                "rag-query",
                "main",
                "main",
                "base",
                "head",
                true,
                List.of()
        );
        return ragRetriever.retrieveFor(syntheticPullRequest).stream()
                .limit(topK)
                .toList();
    }
}
