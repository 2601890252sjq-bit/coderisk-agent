package com.coderisk.persistence;

import com.coderisk.pullrequest.PullRequestRecord;
import com.coderisk.vcs.VcsChangedFile;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class PullRequestJdbcStore {
    private static final TypeReference<List<VcsChangedFile>> CHANGED_FILES_TYPE = new TypeReference<>() {
    };

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public PullRequestJdbcStore(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    public void save(PullRequestRecord pullRequest) {
        jdbcTemplate.update(
                """
                        insert into pull_requests (
                            id, repository_id, pr_number, title, description, author,
                            base_branch, head_branch, base_sha, head_sha, ci_passed, changed_files_json
                        ) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """,
                pullRequest.id(),
                pullRequest.repositoryId(),
                pullRequest.number(),
                pullRequest.title(),
                pullRequest.description(),
                pullRequest.author(),
                pullRequest.baseBranch(),
                pullRequest.headBranch(),
                pullRequest.baseSha(),
                pullRequest.headSha(),
                pullRequest.ciPassed(),
                writeJson(pullRequest.changedFiles())
        );
    }

    public void upsert(PullRequestRecord pullRequest) {
        int updated = jdbcTemplate.update(
                """
                        update pull_requests
                        set title = ?, description = ?, author = ?, base_branch = ?, head_branch = ?,
                            base_sha = ?, head_sha = ?, ci_passed = ?, changed_files_json = ?
                        where id = ?
                        """,
                pullRequest.title(),
                pullRequest.description(),
                pullRequest.author(),
                pullRequest.baseBranch(),
                pullRequest.headBranch(),
                pullRequest.baseSha(),
                pullRequest.headSha(),
                pullRequest.ciPassed(),
                writeJson(pullRequest.changedFiles()),
                pullRequest.id()
        );
        if (updated == 0) {
            save(pullRequest);
        }
    }

    public Optional<PullRequestRecord> findByRepositoryAndNumber(UUID repositoryId, int number) {
        List<PullRequestRecord> pullRequests = jdbcTemplate.query(
                """
                        select id, repository_id, pr_number, title, description, author,
                               base_branch, head_branch, base_sha, head_sha, ci_passed, changed_files_json
                        from pull_requests
                        where repository_id = ? and pr_number = ?
                        """,
                this::mapRow,
                repositoryId,
                number
        );
        return pullRequests.stream().findFirst();
    }

    public PullRequestRecord get(UUID id) {
        List<PullRequestRecord> pullRequests = jdbcTemplate.query(
                """
                        select id, repository_id, pr_number, title, description, author,
                               base_branch, head_branch, base_sha, head_sha, ci_passed, changed_files_json
                        from pull_requests
                        where id = ?
                        """,
                this::mapRow,
                id
        );
        if (pullRequests.isEmpty()) {
            throw new IllegalArgumentException("Pull request not found: " + id);
        }
        return pullRequests.get(0);
    }

    public List<PullRequestRecord> listByRepository(UUID repositoryId) {
        return jdbcTemplate.query(
                """
                        select id, repository_id, pr_number, title, description, author,
                               base_branch, head_branch, base_sha, head_sha, ci_passed, changed_files_json
                        from pull_requests
                        where repository_id = ?
                        order by created_at, id
                        """,
                this::mapRow,
                repositoryId
        );
    }

    private PullRequestRecord mapRow(ResultSet resultSet, int rowNumber) throws SQLException {
        return new PullRequestRecord(
                resultSet.getObject("id", UUID.class),
                resultSet.getObject("repository_id", UUID.class),
                resultSet.getInt("pr_number"),
                resultSet.getString("title"),
                resultSet.getString("description"),
                resultSet.getString("author"),
                resultSet.getString("base_branch"),
                resultSet.getString("head_branch"),
                resultSet.getString("base_sha"),
                resultSet.getString("head_sha"),
                resultSet.getBoolean("ci_passed"),
                readChangedFiles(resultSet.getString("changed_files_json"))
        );
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to serialize pull request changed files.", exception);
        }
    }

    private List<VcsChangedFile> readChangedFiles(String value) {
        try {
            return objectMapper.readValue(value, CHANGED_FILES_TYPE);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to deserialize pull request changed files.", exception);
        }
    }
}
