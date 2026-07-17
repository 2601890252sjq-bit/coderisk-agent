package com.coderisk.repository;

import com.coderisk.persistence.RepositoryJdbcStore;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class RepositoryService {
    private final RepositoryJdbcStore repositoryStore;

    public RepositoryService(RepositoryJdbcStore repositoryStore) {
        this.repositoryStore = repositoryStore;
    }

    public RepositoryRecord create(CreateRepositoryRequest request) {
        RepositoryRecord repository = new RepositoryRecord(
                UUID.randomUUID(),
                request.provider(),
                request.owner(),
                request.name(),
                request.url(),
                request.defaultBranch(),
                "active"
        );
        repositoryStore.save(repository);
        return repository;
    }

    public RepositoryRecord get(UUID id) {
        return repositoryStore.get(id);
    }

    public List<RepositoryRecord> list() {
        return repositoryStore.list();
    }
}
