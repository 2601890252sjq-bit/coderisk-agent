package com.coderisk.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "coderisk.review")
public record ReviewRunProperties(
        String asyncMode
) {
    public boolean isSyncMode() {
        return asyncMode == null || asyncMode.isBlank() || "sync".equalsIgnoreCase(asyncMode);
    }
}
