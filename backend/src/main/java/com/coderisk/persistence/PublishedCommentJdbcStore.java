package com.coderisk.persistence;

import com.coderisk.publishing.PublishedCommentRecord;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public class PublishedCommentJdbcStore {
    private final JdbcTemplate jdbcTemplate;

    public PublishedCommentJdbcStore(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void save(PublishedCommentRecord comment) {
        jdbcTemplate.update(
                """
                        insert into published_comments (
                            id, provider, pull_request_id, review_run_id, finding_id, body,
                            external_comment_id, external_url, published_at
                        ) values (?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """,
                comment.id(),
                comment.provider(),
                comment.pullRequestId(),
                comment.reviewRunId(),
                comment.findingId(),
                comment.body(),
                comment.externalCommentId(),
                comment.externalUrl(),
                comment.publishedAt()
        );
    }

    public PublishedCommentRecord get(UUID id) {
        List<PublishedCommentRecord> comments = jdbcTemplate.query(
                """
                        select id, provider, pull_request_id, review_run_id, finding_id, body,
                               external_comment_id, external_url, published_at
                        from published_comments
                        where id = ?
                        """,
                this::mapRow,
                id
        );
        if (comments.isEmpty()) {
            throw new IllegalArgumentException("Published comment not found: " + id);
        }
        return comments.get(0);
    }

    private PublishedCommentRecord mapRow(ResultSet resultSet, int rowNumber) throws SQLException {
        return new PublishedCommentRecord(
                resultSet.getObject("id", UUID.class),
                resultSet.getString("provider"),
                resultSet.getObject("pull_request_id", UUID.class),
                resultSet.getObject("review_run_id", UUID.class),
                resultSet.getObject("finding_id", UUID.class),
                resultSet.getString("body"),
                resultSet.getString("external_comment_id"),
                resultSet.getString("external_url"),
                resultSet.getObject("published_at", OffsetDateTime.class)
        );
    }
}
