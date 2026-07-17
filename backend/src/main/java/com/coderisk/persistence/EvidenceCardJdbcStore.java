package com.coderisk.persistence;

import com.coderisk.rag.EvidenceCard;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
public class EvidenceCardJdbcStore {
    private final JdbcTemplate jdbcTemplate;

    public EvidenceCardJdbcStore(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void saveAll(Collection<EvidenceCard> cards) {
        cards.forEach(this::save);
    }

    public EvidenceCard get(UUID id) {
        List<EvidenceCard> cards = jdbcTemplate.query(
                """
                        select id, source_type, source_title, file_path, line_start, line_end,
                               summary, confidence, retrieval_reason
                        from evidence_cards
                        where id = ?
                        """,
                this::mapRow,
                id
        );
        if (cards.isEmpty()) {
            throw new IllegalArgumentException("Evidence card not found: " + id);
        }
        return cards.get(0);
    }

    private void save(EvidenceCard card) {
        jdbcTemplate.update(
                """
                        insert into evidence_cards (
                            id, source_type, source_title, file_path, line_start, line_end,
                            summary, confidence, retrieval_reason
                        ) values (?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """,
                card.id(),
                card.sourceType(),
                card.sourceTitle(),
                card.filePath(),
                card.lineStart(),
                card.lineEnd(),
                card.summary(),
                card.confidence(),
                card.retrievalReason()
        );
    }

    private EvidenceCard mapRow(ResultSet resultSet, int rowNumber) throws SQLException {
        return new EvidenceCard(
                resultSet.getObject("id", UUID.class),
                resultSet.getString("source_type"),
                resultSet.getString("source_title"),
                resultSet.getString("file_path"),
                resultSet.getInt("line_start"),
                resultSet.getInt("line_end"),
                resultSet.getString("summary"),
                resultSet.getDouble("confidence"),
                resultSet.getString("retrieval_reason")
        );
    }
}
