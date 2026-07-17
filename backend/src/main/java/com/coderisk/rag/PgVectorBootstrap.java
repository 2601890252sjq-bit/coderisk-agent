package com.coderisk.rag;

import com.coderisk.persistence.RagChunkJdbcStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.SQLException;

@Component
@ConditionalOnProperty(prefix = "coderisk.rag", name = "provider", havingValue = "hybrid")
public class PgVectorBootstrap implements ApplicationListener<ApplicationReadyEvent> {
    private static final Logger log = LoggerFactory.getLogger(PgVectorBootstrap.class);

    private final JdbcTemplate jdbcTemplate;
    private final RagChunkJdbcStore ragChunkJdbcStore;
    private final com.coderisk.config.RagProperties ragProperties;

    public PgVectorBootstrap(
            JdbcTemplate jdbcTemplate,
            RagChunkJdbcStore ragChunkJdbcStore,
            com.coderisk.config.RagProperties ragProperties
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.ragChunkJdbcStore = ragChunkJdbcStore;
        this.ragProperties = ragProperties;
    }

    @Override
    public void onApplicationEvent(ApplicationReadyEvent event) {
        if (!isPostgresql()) {
            log.info("Skipping pgvector bootstrap because the datasource is not PostgreSQL.");
            return;
        }

        try {
            jdbcTemplate.execute("create extension if not exists vector");
            int dimensions = ragProperties.embedding().dimensions();
            jdbcTemplate.execute(
                    "alter table rag_chunks add column if not exists embedding vector(" + dimensions + ")"
            );
            jdbcTemplate.execute("""
                    create index if not exists idx_rag_chunks_embedding
                    on rag_chunks using hnsw (embedding vector_cosine_ops)
                    """);
            ragChunkJdbcStore.markPgVectorAvailable();
            backfillEmbeddings();
            log.info("pgvector bootstrap completed with {} dimensions.", dimensions);
        } catch (Exception exception) {
            log.warn("pgvector bootstrap failed; falling back to JSON cosine similarity. {}", exception.getMessage());
        }
    }

    private void backfillEmbeddings() {
        jdbcTemplate.update("""
                update rag_chunks
                set embedding = cast(embedding_json as vector)
                where embedding is null
                  and embedding_json is not null
                """);
    }

    private boolean isPostgresql() {
        try (var connection = jdbcTemplate.getDataSource().getConnection()) {
            return connection.getMetaData()
                    .getDatabaseProductName()
                    .toLowerCase()
                    .contains("postgresql");
        } catch (SQLException exception) {
            return false;
        }
    }
}
