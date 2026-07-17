package com.coderisk.publishing;

public record ExternalComment(
        String provider,
        String externalId,
        String externalUrl
) {
}
