package com.coderisk.pullrequest;

import com.coderisk.vcs.VcsChangedFile;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.UUID;

public record PullRequestRecord(
        UUID id,
        @JsonProperty("repository_id") UUID repositoryId,
        int number,
        String title,
        String description,
        String author,
        @JsonProperty("base_branch") String baseBranch,
        @JsonProperty("head_branch") String headBranch,
        @JsonProperty("base_sha") String baseSha,
        @JsonProperty("head_sha") String headSha,
        @JsonProperty("ci_passed") boolean ciPassed,
        @JsonProperty("changed_files") List<VcsChangedFile> changedFiles
) {
}
