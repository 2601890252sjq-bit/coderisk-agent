package com.coderisk.rag.springai;

import com.coderisk.config.RagProperties;
import com.coderisk.pullrequest.PullRequestRecord;
import com.coderisk.rag.EvidenceCard;
import com.coderisk.rag.RagRetriever;
import com.coderisk.vcs.VcsChangedFile;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Component
@ConditionalOnProperty(prefix = "coderisk.rag", name = "provider", havingValue = "spring-ai", matchIfMissing = true)
@ConditionalOnBean(VectorStore.class)
public class SpringAiRagRetriever implements RagRetriever {
    private static final int REPOSITORY_SCAN_TOP_K = 1000;

    private final SpringAiRagIndexService ragIndexService;
    private final VectorStore vectorStore;
    private final RagProperties ragProperties;

    public SpringAiRagRetriever(
            SpringAiRagIndexService ragIndexService,
            VectorStore vectorStore,
            RagProperties ragProperties
    ) {
        this.ragIndexService = ragIndexService;
        this.vectorStore = vectorStore;
        this.ragProperties = ragProperties;
    }

    @Override
    public List<EvidenceCard> retrieveFor(PullRequestRecord pullRequest) {
        ragIndexService.ensureIndexed(pullRequest.repositoryId());
        String query = buildQuery(pullRequest);
        List<String> terms = extractTerms(query);

        List<Document> vectorHits = searchRepository(pullRequest.repositoryId(), query, Math.max(ragProperties.topK() * 3, 12));
        List<Document> candidatePool = searchRepository(pullRequest.repositoryId(), query, 50);

        Map<String, ScoredDocument> merged = new LinkedHashMap<>();
        for (int index = 0; index < vectorHits.size(); index++) {
            Document document = vectorHits.get(index);
            double vectorScore = 1.0 - (index * 0.05);
            mergeDocument(merged, document, vectorScore * ragProperties.vectorWeight(), "vector");
        }

        for (Document document : candidatePool) {
            double keywordScore = keywordScore(document.getText(), terms);
            if (keywordScore > 0) {
                mergeDocument(merged, document, keywordScore * ragProperties.keywordWeight(), "keyword");
            }
        }

        for (VcsChangedFile changedFile : pullRequest.changedFiles()) {
            ragIndexService.findByFilePath(pullRequest.repositoryId(), changedFile.filePath())
                    .forEach(document -> mergeDocument(merged, document, 1.0, "changed-file"));
        }

        return merged.values().stream()
                .sorted(Comparator.comparingDouble(ScoredDocument::score).reversed())
                .limit(ragProperties.topK())
                .map(entry -> toEvidenceCard(entry, pullRequest))
                .toList();
    }

    private List<Document> searchRepository(UUID repositoryId, String query, int topK) {
        return vectorStore.similaritySearch(SearchRequest.builder()
                        .query(query)
                        .topK(REPOSITORY_SCAN_TOP_K)
                        .build())
                .stream()
                .filter(document -> repositoryId.toString().equals(stringValue(document.getMetadata().get("repository_id"))))
                .limit(topK)
                .toList();
    }

    private void mergeDocument(
            Map<String, ScoredDocument> merged,
            Document document,
            double score,
            String channel
    ) {
        String key = documentKey(document);
        ScoredDocument existing = merged.get(key);
        if (existing == null) {
            merged.put(key, new ScoredDocument(document, score, List.of(channel)));
            return;
        }
        merged.put(key, new ScoredDocument(
                existing.document(),
                existing.score() + score,
                appendChannel(existing.channels(), channel)
        ));
    }

    private List<String> appendChannel(List<String> channels, String channel) {
        if (channels.contains(channel)) {
            return channels;
        }
        return List.of(channel);
    }

    private EvidenceCard toEvidenceCard(ScoredDocument scored, PullRequestRecord pullRequest) {
        Map<String, Object> metadata = scored.document().getMetadata();
        String filePath = stringValue(metadata.get("file_path"));
        boolean touchesChangedFile = pullRequest.changedFiles().stream()
                .map(VcsChangedFile::filePath)
                .anyMatch(path -> path.equals(filePath) || filePath.contains(path) || path.contains(filePath));
        String channels = String.join(" + ", scored.channels());
        String retrievalReason = touchesChangedFile
                ? "Spring AI vector retrieval (%s) matched changed file %s.".formatted(channels, filePath)
                : "Spring AI vector retrieval (%s) matched query context for %s.".formatted(channels, filePath);

        return new EvidenceCard(
                UUID.nameUUIDFromBytes(documentKey(scored.document()).getBytes()),
                stringValue(metadata.get("source_type")),
                stringValue(metadata.get("source_title")),
                filePath,
                intValue(metadata.get("line_start"), 1),
                intValue(metadata.get("line_end"), 1),
                summarize(scored.document().getText()),
                clampConfidence(scored.score()),
                retrievalReason
        );
    }

    private double keywordScore(String content, List<String> terms) {
        if (content == null || content.isBlank() || terms.isEmpty()) {
            return 0;
        }
        String normalized = content.toLowerCase(Locale.ROOT);
        long matches = terms.stream().filter(normalized::contains).count();
        return matches / (double) terms.size();
    }

    private String buildQuery(PullRequestRecord pullRequest) {
        String changedFiles = pullRequest.changedFiles().stream()
                .map(VcsChangedFile::filePath)
                .reduce((left, right) -> left + " " + right)
                .orElse("");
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

    private String documentKey(Document document) {
        Map<String, Object> metadata = document.getMetadata();
        return stringValue(metadata.get("repository_id"))
                + "|" + stringValue(metadata.get("file_path"))
                + "|" + stringValue(metadata.get("line_start"))
                + "|" + stringValue(metadata.get("line_end"))
                + "|" + document.getText();
    }

    private String summarize(String content) {
        String normalized = content.replaceAll("\\s+", " ").strip();
        if (normalized.length() <= 160) {
            return normalized;
        }
        return normalized.substring(0, 157) + "...";
    }

    private double clampConfidence(double score) {
        return Math.max(0.0, Math.min(0.99, score));
    }

    private String stringValue(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private int intValue(Object value, int defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(String.valueOf(value));
        } catch (NumberFormatException exception) {
            return defaultValue;
        }
    }

    private record ScoredDocument(Document document, double score, List<String> channels) {
    }
}
