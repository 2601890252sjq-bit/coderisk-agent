package com.coderisk.publishing;

import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ExternalCommentPublisherRegistry {
    private final List<ExternalCommentPublisher> publishers;

    public ExternalCommentPublisherRegistry(List<ExternalCommentPublisher> publishers) {
        this.publishers = publishers;
    }

    public ExternalCommentPublisher getPublisher(String provider) {
        return publishers.stream()
                .filter(publisher -> publisher.supports(provider))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Unsupported comment provider: " + provider
                ));
    }
}
