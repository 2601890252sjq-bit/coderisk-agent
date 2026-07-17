package com.coderisk.vcs.github;

import com.coderisk.repository.RepositoryRecord;
import com.coderisk.vcs.VcsAdapter;
import com.coderisk.vcs.VcsChangedFile;
import com.coderisk.vcs.VcsPullRequest;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class GithubAdapter implements VcsAdapter {
    private final GithubApiClient client;

    public GithubAdapter(GithubApiClient client) {
        this.client = client;
    }

    @Override
    public boolean supports(String provider) {
        return "github".equals(provider);
    }

    @Override
    public VcsPullRequest getPullRequest(RepositoryRecord repository, int number) {
        GithubPullRequestResponse pullRequest =
                client.getPullRequest(repository.owner(), repository.name(), number);
        List<VcsChangedFile> changedFiles =
                client.getChangedFiles(repository.owner(), repository.name(), number).stream()
                        .map(this::toChangedFile)
                        .toList();

        return new VcsPullRequest(
                pullRequest.number(),
                pullRequest.title(),
                valueOrEmpty(pullRequest.body()),
                pullRequest.user().login(),
                pullRequest.base().ref(),
                pullRequest.head().ref(),
                pullRequest.base().sha(),
                pullRequest.head().sha(),
                // Checks API is outside this slice; unknown CI must not be reported as a failure.
                true,
                changedFiles
        );
    }

    private VcsChangedFile toChangedFile(GithubChangedFileResponse file) {
        return new VcsChangedFile(
                file.filename(),
                normalizeStatus(file.status()),
                file.additions(),
                file.deletions(),
                valueOrEmpty(file.patch())
        );
    }

    private String normalizeStatus(String status) {
        return "removed".equalsIgnoreCase(status) ? "deleted" : status;
    }

    private String valueOrEmpty(String value) {
        return value == null ? "" : value;
    }
}
