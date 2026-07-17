package com.coderisk.rag;

import com.coderisk.config.RagProperties;
import com.coderisk.persistence.RagChunkJdbcStore;
import com.coderisk.pullrequest.PullRequestRecord;
import com.coderisk.vcs.VcsChangedFile;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@ConditionalOnProperty(prefix = "coderisk.rag", name = "provider", havingValue = "hybrid")
public class HybridRagRetriever implements RagRetriever {
    private final RagIndexService ragIndexService;
    private final RagChunkJdbcStore ragChunkJdbcStore;
    private final EmbeddingService embeddingService;
    private final RagProperties ragProperties;

    public HybridRagRetriever(
            RagIndexService ragIndexService,
            RagChunkJdbcStore ragChunkJdbcStore,
            EmbeddingService embeddingService,
            RagProperties ragProperties
    ) {
        this.ragIndexService = ragIndexService;
        this.ragChunkJdbcStore = ragChunkJdbcStore;
        this.embeddingService = embeddingService;
        this.ragProperties = ragProperties;
    }

    @Override
    public List<EvidenceCard> retrieveFor(PullRequestRecord pullRequest) {
        ragIndexService.ensureIndexed(pullRequest.repositoryId());
        String query = buildQuery(pullRequest);
        return retrieveForRepository(pullRequest.repositoryId(), query, pullRequest);
    }

    public List<EvidenceCard> retrieveForRepository(UUID repositoryId, String query, PullRequestRecord pullRequest) {
        ragIndexService.ensureIndexed(repositoryId);
        float[] queryEmbedding = embeddingService.embed(query);
        List<String> terms = extractTerms(query);

        Map<UUID, AggregatedScore> scores = new LinkedHashMap<>();
        mergeScores(scores, ragChunkJdbcStore.searchByVector(repositoryId, queryEmbedding, ragProperties.topK()), ragProperties.vectorWeight(), "vector");
        mergeScores(scores, ragChunkJdbcStore.searchByKeyword(repositoryId, terms, ragProperties.topK()), ragProperties.keywordWeight(), "keyword");

        return scores.values().stream()
                .sorted(Comparator.comparingDouble(AggregatedScore::score).reversed())
                .limit(ragProperties.topK())
                .map(entry -> toEvidenceCard(entry, pullRequest))
                .toList();
    }

    private void mergeScores(
            Map<UUID, AggregatedScore> scores,
            List<ScoredRagChunk> hits,
            double weight,
            String channel
    ) {
        for (ScoredRagChunk hit : hits) {
            UUID chunkId = hit.chunk().id();
            AggregatedScore existing = scores.get(chunkId);
            double contribution = hit.score() * weight;
            if (existing == null) {
                scores.put(chunkId, new AggregatedScore(hit.chunk(), contribution, List.of(channel)));
            } else {
                scores.put(chunkId, new AggregatedScore(
                        existing.chunk(),
                        existing.score() + contribution,
                        appendReason(existing.reasons(), channel)
                ));
            }
        }
    }

    private List<String> appendReason(List<String> reasons, String channel) {
        if (reasons.contains(channel)) {
            return reasons;
        }
        List<String> updated = new ArrayList<>(reasons);
        updated.add(channel);
        return updated;
    }

    private EvidenceCard toEvidenceCard(AggregatedScore aggregated, PullRequestRecord pullRequest) {
        RagChunkRecord chunk = aggregated.chunk();
        String summary = summarize(chunk.content());
        String retrievalReason = buildRetrievalReason(aggregated, pullRequest, chunk);
        return new EvidenceCard(
                chunk.id(),
                chunk.sourceType(),
                chunk.sourceTitle(),
                chunk.filePath(),
                chunk.lineStart(),
                chunk.lineEnd(),
                summary,
                clampConfidence(aggregated.score()),
                retrievalReason
        );
    }

    private String buildRetrievalReason(AggregatedScore aggregated, PullRequestRecord pullRequest, RagChunkRecord chunk) {
        boolean touchesChangedFile = pullRequest.changedFiles().stream()
                .map(VcsChangedFile::filePath)
                .anyMatch(path -> path.equals(chunk.filePath()) || chunk.filePath().contains(path) || path.contains(chunk.filePath()));
        String channels = String.join(" + ", aggregated.reasons());
        if (touchesChangedFile) {
            return "Hybrid retrieval (%s) matched changed file %s.".formatted(channels, chunk.filePath());
        }
        return "Hybrid retrieval (%s) matched query context for %s.".formatted(channels, chunk.filePath());
    }

    private double clampConfidence(double score) {
        return Math.max(0.0, Math.min(0.99, score));
    }

    private String summarize(String content) {
        String normalized = content.replaceAll("\\s+", " ").strip();
        if (normalized.length() <= 160) {
            return normalized;
        }
        return normalized.substring(0, 157) + "...";
    }

    private String buildQuery(PullRequestRecord pullRequest) {
        String changedFiles = pullRequest.changedFiles().stream()
                .map(VcsChangedFile::filePath)
                .collect(Collectors.joining(" "));
        return String.join(
                "\n",
                pullRequest.title(),
                pullRequest.description() == null ? "" : pullRequest.description(),
                changedFiles
        ).strip();
    }

    private List<String> extractTerms(String query) {
        return List.of(query.toLowerCase(Locale.ROOT).split("[^a-z0-9]+")).stream()
                .filter(term -> term.length() >= 4)
                .distinct()
                .limit(8)
                .toList();
    }

    private record AggregatedScore(RagChunkRecord chunk, double score, List<String> reasons) {
    }
}
