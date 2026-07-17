package com.coderisk.publishing;

import com.coderisk.repository.RepositoryRecord;
import com.coderisk.vcs.github.GithubApiClient;
import com.coderisk.vcs.github.GithubCommentResponse;
import org.springframework.stereotype.Component;

@Component
public class GithubExternalCommentPublisher implements ExternalCommentPublisher {
    private final GithubApiClient client;

    public GithubExternalCommentPublisher(GithubApiClient client) {
        this.client = client;
    }

    @Override
    public boolean supports(String provider) {
        return "github".equals(provider);
    }

    @Override
    public ExternalComment publish(RepositoryRecord repository, int pullRequestNumber, String body) {
        GithubCommentResponse response = client.createPullRequestComment(
                repository.owner(),
                repository.name(),
                pullRequestNumber,
                body
        );
        return new ExternalComment("github", Long.toString(response.id()), response.htmlUrl());
    }
}
