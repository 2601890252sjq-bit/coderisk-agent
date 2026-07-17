package com.coderisk.persistence;

import com.coderisk.publishing.PublishedCommentRecord;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@JdbcTest
@Import(PublishedCommentJdbcStore.class)
class PublishedCommentJdbcStoreTest {

    @Autowired
    private PublishedCommentJdbcStore store;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void savesExternalCommentIdentityAndUrl() {
        UUID repositoryId = UUID.randomUUID();
        UUID pullRequestId = UUID.randomUUID();
        UUID reviewRunId = UUID.randomUUID();
        jdbcTemplate.update(
                """
                        insert into repositories (
                            id, provider, owner_name, repository_name, url, default_branch, status
                        ) values (?, 'github', 'octo', 'demo', 'https://github.com/octo/demo', 'main', 'active')
                        """,
                repositoryId
        );
        jdbcTemplate.update(
                """
                        insert into pull_requests (
                            id, repository_id, pr_number, title, description, author,
                            base_branch, head_branch, base_sha, head_sha, ci_passed, changed_files_json
                        ) values (?, ?, 7, 'Title', '', 'alice', 'main', 'feature', 'base', 'head', true, '[]')
                        """,
                pullRequestId,
                repositoryId
        );
        jdbcTemplate.update(
                """
                        insert into review_runs (
                            id, pull_request_id, status, trigger_type, risk_score, risk_level, created_at
                        ) values (?, ?, 'PUBLISHING', 'manual', 3, 'MEDIUM', current_timestamp)
                        """,
                reviewRunId,
                pullRequestId
        );
        PublishedCommentRecord comment = new PublishedCommentRecord(
                UUID.randomUUID(),
                "github",
                pullRequestId,
                reviewRunId,
                null,
                "approved body",
                "98765",
                "https://github.com/octo/demo/pull/7#issuecomment-98765",
                OffsetDateTime.now().truncatedTo(ChronoUnit.MICROS)
        );

        store.save(comment);

        assertThat(store.get(comment.id())).isEqualTo(comment);
    }
}
