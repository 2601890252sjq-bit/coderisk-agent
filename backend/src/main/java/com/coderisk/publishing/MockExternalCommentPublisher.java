package com.coderisk.publishing;

import com.coderisk.repository.RepositoryRecord;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class MockExternalCommentPublisher implements ExternalCommentPublisher {

    @Override
    public boolean supports(String provider) {
        return "github_mock".equals(provider);
    }

    @Override
    public ExternalComment publish(RepositoryRecord repository, int pullRequestNumber, String body) {
        String externalId = UUID.randomUUID().toString();
        String externalUrl = "%s/pull/%d#comment-%s".formatted(
                repository.url(),
                pullRequestNumber,
                externalId
        );
        return new ExternalComment("github_mock", externalId, externalUrl);
    }
}
