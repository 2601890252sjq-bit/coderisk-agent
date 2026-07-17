package com.coderisk.publishing;

import com.coderisk.repository.RepositoryRecord;

public interface ExternalCommentPublisher {
    boolean supports(String provider);

    ExternalComment publish(RepositoryRecord repository, int pullRequestNumber, String body);
}
