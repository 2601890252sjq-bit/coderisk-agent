package com.coderisk.common.api;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class ApiExceptionHandlerTest {
    private final ApiExceptionHandler handler = new ApiExceptionHandler();

    @Test
    void mapsInvalidGithubTokenToUnauthorizedError() {
        var response = handler.handleGithubResponse(githubError(HttpStatus.UNAUTHORIZED, new HttpHeaders()));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody().error().code()).isEqualTo("GITHUB_UNAUTHORIZED");
        assertThat(response.getBody().error().message())
                .isEqualTo("GitHub token is invalid or expired.");
        assertThat(response.getBody().requestId()).startsWith("req_");
    }

    @Test
    void mapsGithubRateLimitWithResetTime() {
        HttpHeaders headers = new HttpHeaders();
        headers.add("X-RateLimit-Remaining", "0");
        headers.add("X-RateLimit-Reset", "1784250000");

        var response = handler.handleGithubResponse(githubError(HttpStatus.FORBIDDEN, headers));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
        assertThat(response.getBody().error().code()).isEqualTo("GITHUB_RATE_LIMITED");
        assertThat(response.getBody().error().message()).contains("1784250000");
    }

    @Test
    void mapsMissingGithubPullRequestToNotFoundError() {
        var response = handler.handleGithubResponse(githubError(HttpStatus.NOT_FOUND, new HttpHeaders()));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody().error().code()).isEqualTo("GITHUB_NOT_FOUND");
        assertThat(response.getBody().error().message())
                .isEqualTo("GitHub repository or pull request was not found.");
    }

    private HttpClientErrorException githubError(HttpStatus status, HttpHeaders headers) {
        return HttpClientErrorException.create(
                status,
                status.getReasonPhrase(),
                headers,
                new byte[0],
                StandardCharsets.UTF_8
        );
    }
}
