package com.coderisk.risk;

public record ChangedFileRiskInput(
        String filePath,
        String changeType,
        int additions,
        int deletions
) {
    public int totalChanges() {
        return additions + deletions;
    }
}
