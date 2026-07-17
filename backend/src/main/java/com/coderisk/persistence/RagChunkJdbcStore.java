package com.coderisk.persistence;

import com.coderisk.rag.RagChunkRecord;
import com.coderisk.rag.ScoredRagChunk;
import com.coderisk.rag.VectorMath;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Repository
public class RagChunkJdbcStore {
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;
    private volatile Boolean pgVectorAvailable;

    public RagChunkJdbcStore(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    public int countByRepository(UUID repositoryId) {
        Integer count = jdbcTemplate.queryForObject(
                "select count(*) from rag_chunks where repository_id = ?",
                Integer.class,
                repositoryId
        );
        return count == null ? 0 : count;
    }

    public void save(RagChunkRecord chunk, boolean writePgVector) {
        UUID existingId = findIdByHash(chunk.repositoryId(), chunk.contentHash());
        if (existingId == null) {
            jdbcTemplate.update(
                    """
                            insert into rag_chunks (
                                id, repository_id, source_type, source_title, file_path,
                                line_start, line_end, content, content_hash, embedding_json, indexed_at
                            ) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                            """,
                    chunk.id(),
                    chunk.repositoryId(),
                    chunk.sourceType(),
                    chunk.sourceTitle(),
                    chunk.filePath(),
                    chunk.lineStart(),
                    chunk.lineEnd(),
                    chunk.content(),
                    chunk.contentHash(),
                    toJson(chunk.embedding()),
                    java.sql.Timestamp.from(chunk.indexedAt())
            );
        } else {
            jdbcTemplate.update(
                    """
                            update rag_chunks
                            set source_type = ?,
                                source_title = ?,
                                file_path = ?,
                                line_start = ?,
                                line_end = ?,
                                content = ?,
                                embedding_json = ?,
                                indexed_at = ?
                            where id = ?
                            """,
                    chunk.sourceType(),
                    chunk.sourceTitle(),
                    chunk.filePath(),
                    chunk.lineStart(),
                    chunk.lineEnd(),
                    chunk.content(),
                    toJson(chunk.embedding()),
                    java.sql.Timestamp.from(chunk.indexedAt()),
                    existingId
            );
        }

        UUID persistedId = existingId == null ? chunk.id() : existingId;
        if (writePgVector && isPgVectorAvailable()) {
            jdbcTemplate.update(
                    "update rag_chunks set embedding = cast(? as vector) where id = ?",
                    VectorMath.toPgVectorLiteral(chunk.embedding()),
                    persistedId
            );
        }
    }

    private UUID findIdByHash(UUID repositoryId, String contentHash) {
        List<UUID> ids = jdbcTemplate.query(
                "select id from rag_chunks where repository_id = ? and content_hash = ?",
                (resultSet, rowNumber) -> resultSet.getObject("id", UUID.class),
                repositoryId,
                contentHash
        );
        return ids.isEmpty() ? null : ids.get(0);
    }

    public void save(RagChunkRecord chunk) {
        save(chunk, isPgVectorAvailable());
    }

    public List<ScoredRagChunk> searchByVector(UUID repositoryId, float[] queryEmbedding, int limit) {
        if (isPgVectorAvailable()) {
            return searchByPgVector(repositoryId, queryEmbedding, limit);
        }
        return searchByJsonSimilarity(repositoryId, queryEmbedding, limit);
    }

    public List<ScoredRagChunk> searchByKeyword(UUID repositoryId, List<String> terms, int limit) {
        if (terms.isEmpty()) {
            return List.of();
        }

        StringBuilder sql = new StringBuilder("""
                select id, repository_id, source_type, source_title, file_path,
                       line_start, line_end, content, content_hash, embedding_json, indexed_at
                from rag_chunks
                where repository_id = ?
                """);
        List<Object> params = new ArrayList<>();
        params.add(repositoryId);

        for (String term : terms) {
            sql.append(" and lower(content) like ?");
            params.add("%" + term.toLowerCase(Locale.ROOT) + "%");
        }
        sql.append(" limit ?");
        params.add(limit);

        return jdbcTemplate.query(sql.toString(), this::mapScoredKeywordRow, params.toArray());
    }

    public List<RagChunkRecord> listByRepository(UUID repositoryId) {
        return jdbcTemplate.query(
                """
                        select id, repository_id, source_type, source_title, file_path,
                               line_start, line_end, content, content_hash, embedding_json, indexed_at
                        from rag_chunks
                        where repository_id = ?
                        order by file_path, line_start
                        """,
                this::mapRow,
                repositoryId
        );
    }

    public void deleteByRepository(UUID repositoryId) {
        jdbcTemplate.update("delete from rag_chunks where repository_id = ?", repositoryId);
    }

    public boolean isPgVectorAvailable() {
        if (pgVectorAvailable != null) {
            return pgVectorAvailable;
        }
        synchronized (this) {
            if (pgVectorAvailable != null) {
                return pgVectorAvailable;
            }
            Integer count = jdbcTemplate.queryForObject(
                    """
                            select count(*)
                            from information_schema.columns
                            where table_name = 'rag_chunks'
                              and column_name = 'embedding'
                            """,
                    Integer.class
            );
            pgVectorAvailable = count != null && count > 0;
            return pgVectorAvailable;
        }
    }

    public void markPgVectorAvailable() {
        pgVectorAvailable = true;
    }

    private List<ScoredRagChunk> searchByPgVector(UUID repositoryId, float[] queryEmbedding, int limit) {
        String literal = VectorMath.toPgVectorLiteral(queryEmbedding);
        return jdbcTemplate.query(
                """
                        select id, repository_id, source_type, source_title, file_path,
                               line_start, line_end, content, content_hash, embedding_json, indexed_at,
                               1 - (embedding <=> cast(? as vector)) as score
                        from rag_chunks
                        where repository_id = ?
                          and embedding is not null
                        order by embedding <=> cast(? as vector)
                        limit ?
                        """,
                (resultSet, rowNumber) -> new ScoredRagChunk(mapRow(resultSet, rowNumber), resultSet.getDouble("score")),
                literal,
                repositoryId,
                literal,
                limit
        );
    }

    private List<ScoredRagChunk> searchByJsonSimilarity(UUID repositoryId, float[] queryEmbedding, int limit) {
        List<RagChunkRecord> chunks = listByRepository(repositoryId);
        return chunks.stream()
                .map(chunk -> new ScoredRagChunk(chunk, VectorMath.cosineSimilarity(queryEmbedding, chunk.embedding())))
                .sorted(Comparator.comparingDouble(ScoredRagChunk::score).reversed())
                .limit(limit)
                .toList();
    }

    private ScoredRagChunk mapScoredKeywordRow(ResultSet resultSet, int rowNumber) throws SQLException {
        return new ScoredRagChunk(mapRow(resultSet, rowNumber), 1.0);
    }

    private RagChunkRecord mapRow(ResultSet resultSet, int rowNumber) throws SQLException {
        return new RagChunkRecord(
                resultSet.getObject("id", UUID.class),
                resultSet.getObject("repository_id", UUID.class),
                resultSet.getString("source_type"),
                resultSet.getString("source_title"),
                resultSet.getString("file_path"),
                resultSet.getInt("line_start"),
                resultSet.getInt("line_end"),
                resultSet.getString("content"),
                resultSet.getString("content_hash"),
                fromJson(resultSet.getString("embedding_json")),
                resultSet.getTimestamp("indexed_at").toInstant()
        );
    }

    private String toJson(float[] embedding) {
        try {
            return objectMapper.writeValueAsString(embedding);
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to serialize embedding.", exception);
        }
    }

    private float[] fromJson(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<>() {
            });
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to deserialize embedding.", exception);
        }
    }
}
