package com.coderisk.vcs;

import com.fasterxml.jackson.annotation.JsonProperty;

public record VcsChangedFile(
        @JsonProperty("file_path") String filePath,
        @JsonProperty("change_type") String changeType,
        int additions,
        int deletions,
        String patch
) {
}
