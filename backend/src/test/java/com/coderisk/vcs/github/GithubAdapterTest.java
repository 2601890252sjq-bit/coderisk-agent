package com.coderisk.vcs.github;

import com.coderisk.repository.RepositoryRecord;
import com.coderisk.vcs.VcsPullRequest;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GithubAdapterTest {

    @Test
    void mapsGithubPullRequestAndChangedFilesToVcsModel() {
        GithubApiClient client = mock(GithubApiClient.class);
        when(client.getPullRequest("octo", "demo", 7)).thenReturn(new GithubPullRequestResponse(
                7,
                "Protect refund transitions",
                null,
                new GithubUserResponse("alice"),
                new GithubRefResponse("main", "base-sha"),
                new GithubRefResponse("feature/refund", "head-sha")
        ));
        when(client.getChangedFiles("octo", "demo", 7)).thenReturn(List.of(
                new GithubChangedFileResponse(
                        "src/payment/RefundService.java",
                        "modified",
                        12,
                        3,
                        "@@ refund transition"
                ),
                new GithubChangedFileResponse(
                        "src/test/RefundServiceTest.java",
                        "removed",
                        0,
                        20,
                        null
                )
        ));
        GithubAdapter adapter = new GithubAdapter(client);
        RepositoryRecord repository = new RepositoryRecord(
                UUID.randomUUID(),
                "github",
                "octo",
                "demo",
                "https://github.com/octo/demo",
                "main",
                "active"
        );

        VcsPullRequest pullRequest = adapter.getPullRequest(repository, 7);

        assertThat(adapter.supports("github")).isTrue();
        assertThat(adapter.supports("github_mock")).isFalse();
        assertThat(pullRequest.number()).isEqualTo(7);
        assertThat(pullRequest.description()).isEmpty();
        assertThat(pullRequest.author()).isEqualTo("alice");
        assertThat(pullRequest.baseBranch()).isEqualTo("main");
        assertThat(pullRequest.headBranch()).isEqualTo("feature/refund");
        assertThat(pullRequest.changedFiles()).hasSize(2);
        assertThat(pullRequest.changedFiles().get(1).changeType()).isEqualTo("deleted");
        assertThat(pullRequest.changedFiles().get(1).patch()).isEmpty();
    }
}
