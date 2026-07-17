package com.coderisk.rag.springai;

import com.coderisk.rag.ChunkDraft;
import com.coderisk.rag.ChunkingService;
import com.coderisk.rag.DemoRagCorpus;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
@ConditionalOnProperty(prefix = "coderisk.rag", name = "provider", havingValue = "spring-ai", matchIfMissing = true)
@ConditionalOnBean(VectorStore.class)
public class SpringAiRagIndexService {
    private final VectorStore vectorStore;
    private final ChunkingService chunkingService;
    private final DemoRagCorpus demoRagCorpus;
    private final Map<UUID, List<Document>> documentsByRepository = new ConcurrentHashMap<>();

    public SpringAiRagIndexService(
            VectorStore vectorStore,
            ChunkingService chunkingService,
            DemoRagCorpus demoRagCorpus
    ) {
        this.vectorStore = vectorStore;
        this.chunkingService = chunkingService;
        this.demoRagCorpus = demoRagCorpus;
    }

    public void ensureIndexed(UUID repositoryId) {
        if (countByRepository(repositoryId) > 0) {
            return;
        }
        indexDemoCorpus(repositoryId);
    }

    public List<Document> findByFilePath(UUID repositoryId, String filePath) {
        ensureIndexed(repositoryId);
        return documentsByRepository.getOrDefault(repositoryId, List.of()).stream()
                .filter(document -> filePath.equals(String.valueOf(document.getMetadata().get("file_path"))))
                .toList();
    }

    public int reindex(UUID repositoryId) {
        deleteByRepository(repositoryId);
        return indexDemoCorpus(repositoryId);
    }

    public int indexDemoCorpus(UUID repositoryId) {
        List<Document> documents = new ArrayList<>();
        for (DemoRagCorpus.CorpusDocument corpusDocument : demoRagCorpus.documents()) {
            List<ChunkDraft> drafts = chunkingService.chunkDocument(
                    corpusDocument.sourceType(),
                    corpusDocument.sourceTitle(),
                    corpusDocument.filePath(),
                    corpusDocument.content()
            );
            for (ChunkDraft draft : drafts) {
                documents.add(toDocument(repositoryId, draft));
            }
        }
        if (!documents.isEmpty()) {
            vectorStore.add(documents);
            documentsByRepository.put(repositoryId, List.copyOf(documents));
        }
        return documents.size();
    }

    public int countByRepository(UUID repositoryId) {
        return documentsByRepository.getOrDefault(repositoryId, List.of()).size();
    }

    public void deleteByRepository(UUID repositoryId) {
        vectorStore.delete("repository_id == '" + repositoryId + "'");
        documentsByRepository.remove(repositoryId);
    }

    private Document toDocument(UUID repositoryId, ChunkDraft draft) {
        return new Document(
                draft.content(),
                Map.of(
                        "repository_id", repositoryId.toString(),
                        "source_type", draft.sourceType(),
                        "source_title", draft.sourceTitle(),
                        "file_path", draft.filePath(),
                        "line_start", String.valueOf(draft.lineStart()),
                        "line_end", String.valueOf(draft.lineEnd())
                )
        );
    }
}
