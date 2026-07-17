package com.coderisk.publishing;

import com.coderisk.repository.RepositoryRecord;
import com.coderisk.vcs.github.GithubApiClient;
import com.coderisk.vcs.github.GithubCommentResponse;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GithubExternalCommentPublisherTest {

    @Test
    void publishesConversationCommentThroughGithubApi() {
        GithubApiClient client = mock(GithubApiClient.class);
        when(client.createPullRequestComment("octo", "demo", 7, "approved body"))
                .thenReturn(new GithubCommentResponse(
                        98765L,
                        "https://github.com/octo/demo/pull/7#issuecomment-98765"
                ));
        GithubExternalCommentPublisher publisher = new GithubExternalCommentPublisher(client);
        RepositoryRecord repository = new RepositoryRecord(
                UUID.randomUUID(),
                "github",
                "octo",
                "demo",
                "https://github.com/octo/demo",
                "main",
                "active"
        );

        ExternalComment comment = publisher.publish(repository, 7, "approved body");

        assertThat(publisher.supports("github")).isTrue();
        assertThat(comment.provider()).isEqualTo("github");
        assertThat(comment.externalId()).isEqualTo("98765");
        assertThat(comment.externalUrl())
                .isEqualTo("https://github.com/octo/demo/pull/7#issuecomment-98765");
        verify(client).createPullRequestComment("octo", "demo", 7, "approved body");
    }
}
