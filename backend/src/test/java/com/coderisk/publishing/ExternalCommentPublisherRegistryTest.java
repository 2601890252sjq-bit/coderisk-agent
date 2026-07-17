package com.coderisk.publishing;

import com.coderisk.repository.RepositoryRecord;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ExternalCommentPublisherRegistryTest {

    @Test
    void selectsPublisherByRepositoryProvider() {
        ExternalCommentPublisher githubPublisher = mock(ExternalCommentPublisher.class);
        ExternalCommentPublisher mockPublisher = mock(ExternalCommentPublisher.class);
        when(githubPublisher.supports("github")).thenReturn(true);
        when(mockPublisher.supports("github")).thenReturn(false);
        ExternalCommentPublisherRegistry registry =
                new ExternalCommentPublisherRegistry(List.of(mockPublisher, githubPublisher));

        assertThat(registry.getPublisher("github")).isSameAs(githubPublisher);
    }

    @Test
    void rejectsUnsupportedProvider() {
        ExternalCommentPublisherRegistry registry = new ExternalCommentPublisherRegistry(List.of());

        assertThatThrownBy(() -> registry.getPublisher("gitlab"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Unsupported comment provider: gitlab");
    }

    @Test
    void mockPublisherReturnsTraceableCommentUrl() {
        MockExternalCommentPublisher publisher = new MockExternalCommentPublisher();
        RepositoryRecord repository = new RepositoryRecord(
                UUID.randomUUID(),
                "github_mock",
                "demo",
                "payment-service",
                "https://github.com/mock/payment-service",
                "main",
                "active"
        );

        ExternalComment comment = publisher.publish(repository, 42, "review body");

        assertThat(publisher.supports("github_mock")).isTrue();
        assertThat(comment.provider()).isEqualTo("github_mock");
        assertThat(comment.externalId()).isNotBlank();
        assertThat(comment.externalUrl())
                .startsWith("https://github.com/mock/payment-service/pull/42#comment-");
    }
}
