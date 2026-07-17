package com.coderisk.repository;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

public record CreateRepositoryRequest(
        @NotBlank String provider,
        @NotBlank String owner,
        @NotBlank String name,
        @NotBlank String url,
        @JsonProperty("default_branch") @NotBlank String defaultBranch
) {
}
