package com.coderisk.persistence;

import com.coderisk.repository.RepositoryRecord;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

@Repository
public class RepositoryJdbcStore {
    private final JdbcTemplate jdbcTemplate;

    public RepositoryJdbcStore(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void save(RepositoryRecord repository) {
        jdbcTemplate.update(
                """
                        insert into repositories (
                            id, provider, owner_name, repository_name, url, default_branch, status
                        ) values (?, ?, ?, ?, ?, ?, ?)
                        """,
                repository.id(),
                repository.provider(),
                repository.owner(),
                repository.name(),
                repository.url(),
                repository.defaultBranch(),
                repository.status()
        );
    }

    public RepositoryRecord get(UUID id) {
        List<RepositoryRecord> repositories = jdbcTemplate.query(
                """
                        select id, provider, owner_name, repository_name, url, default_branch, status
                        from repositories
                        where id = ?
                        """,
                this::mapRow,
                id
        );
        if (repositories.isEmpty()) {
            throw new IllegalArgumentException("Repository not found: " + id);
        }
        return repositories.get(0);
    }

    public List<RepositoryRecord> list() {
        return jdbcTemplate.query(
                """
                        select id, provider, owner_name, repository_name, url, default_branch, status
                        from repositories
                        order by created_at, id
                        """,
                this::mapRow
        );
    }

    private RepositoryRecord mapRow(ResultSet resultSet, int rowNumber) throws SQLException {
        return new RepositoryRecord(
                resultSet.getObject("id", UUID.class),
                resultSet.getString("provider"),
                resultSet.getString("owner_name"),
                resultSet.getString("repository_name"),
                resultSet.getString("url"),
                resultSet.getString("default_branch"),
                resultSet.getString("status")
        );
    }
}
