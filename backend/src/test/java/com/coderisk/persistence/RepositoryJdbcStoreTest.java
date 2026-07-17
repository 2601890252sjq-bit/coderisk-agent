package com.coderisk.persistence;

import com.coderisk.repository.RepositoryRecord;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@JdbcTest
@Import(RepositoryJdbcStore.class)
class RepositoryJdbcStoreTest {

    @Autowired
    private RepositoryJdbcStore store;

    @Test
    void savesAndLoadsRepositoryRecords() {
        RepositoryRecord repository = new RepositoryRecord(
                UUID.randomUUID(),
                "github_mock",
                "demo",
                "coderisk-demo-shop",
                "https://github.com/demo/coderisk-demo-shop",
                "main",
                "active"
        );

        store.save(repository);

        assertThat(store.get(repository.id())).isEqualTo(repository);
        assertThat(store.list()).containsExactly(repository);
    }
}
