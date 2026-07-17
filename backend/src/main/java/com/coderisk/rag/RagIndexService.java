package com.coderisk.rag;

import com.coderisk.persistence.RagChunkJdbcStore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Service
@ConditionalOnProperty(prefix = "coderisk.rag", name = "provider", havingValue = "hybrid")
public class RagIndexService {
    private final RagChunkJdbcStore ragChunkJdbcStore;
    private final ChunkingService chunkingService;
    private final EmbeddingService embeddingService;
    private final DemoRagCorpus demoRagCorpus;

    public RagIndexService(
            RagChunkJdbcStore ragChunkJdbcStore,
            ChunkingService chunkingService,
            EmbeddingService embeddingService,
            DemoRagCorpus demoRagCorpus
    ) {
        this.ragChunkJdbcStore = ragChunkJdbcStore;
        this.chunkingService = chunkingService;
        this.embeddingService = embeddingService;
        this.demoRagCorpus = demoRagCorpus;
    }

    public void ensureIndexed(UUID repositoryId) {
        if (ragChunkJdbcStore.countByRepository(repositoryId) > 0) {
            return;
        }
        indexDemoCorpus(repositoryId);
    }

    public int reindex(UUID repositoryId) {
        ragChunkJdbcStore.deleteByRepository(repositoryId);
        return indexDemoCorpus(repositoryId);
    }

    public int indexDemoCorpus(UUID repositoryId) {
        int indexed = 0;
        boolean writePgVector = ragChunkJdbcStore.isPgVectorAvailable();
        for (DemoRagCorpus.CorpusDocument document : demoRagCorpus.documents()) {
            List<ChunkDraft> drafts = chunkingService.chunkDocument(
                    document.sourceType(),
                    document.sourceTitle(),
                    document.filePath(),
                    document.content()
            );
            for (ChunkDraft draft : drafts) {
                float[] embedding = embeddingService.embed(buildEmbeddingInput(draft));
                RagChunkRecord chunk = new RagChunkRecord(
                        UUID.randomUUID(),
                        repositoryId,
                        draft.sourceType(),
                        draft.sourceTitle(),
                        draft.filePath(),
                        draft.lineStart(),
                        draft.lineEnd(),
                        draft.content(),
                        contentHash(repositoryId, draft),
                        embedding,
                        Instant.now()
                );
                ragChunkJdbcStore.save(chunk, writePgVector);
                indexed++;
            }
        }
        return indexed;
    }

    private String buildEmbeddingInput(ChunkDraft draft) {
        return draft.sourceTitle() + "\n" + draft.filePath() + "\n" + draft.content();
    }

    private String contentHash(UUID repositoryId, ChunkDraft draft) {
        String payload = repositoryId
                + "|" + draft.filePath()
                + "|" + draft.lineStart()
                + "|" + draft.lineEnd()
                + "|" + draft.content();
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(payload.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable.", exception);
        }
    }
}
