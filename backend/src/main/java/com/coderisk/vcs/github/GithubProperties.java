package com.coderisk.vcs.github;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "coderisk.github")
public record GithubProperties(
        String apiBaseUrl,
        String token
) {
    public GithubProperties {
        if (apiBaseUrl == null || apiBaseUrl.isBlank()) {
            apiBaseUrl = "https://api.github.com";
        }
    }
}
