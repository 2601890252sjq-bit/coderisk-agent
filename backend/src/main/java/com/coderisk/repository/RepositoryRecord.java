package com.coderisk.repository;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

public record RepositoryRecord(
        UUID id,
        String provider,
        String owner,
        String name,
        String url,
        @JsonProperty("default_branch") String defaultBranch,
        String status
) {
}
