package com.coderisk.common.api;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(RestClientResponseException.class)
    public ResponseEntity<ApiErrorResponse> handleGithubResponse(RestClientResponseException exception) {
        HttpStatus status = HttpStatus.resolve(exception.getStatusCode().value());
        if (status == HttpStatus.UNAUTHORIZED) {
            return error(
                    HttpStatus.UNAUTHORIZED,
                    "GITHUB_UNAUTHORIZED",
                    "GitHub token is invalid or expired."
            );
        }
        if (status == HttpStatus.NOT_FOUND) {
            return error(
                    HttpStatus.NOT_FOUND,
                    "GITHUB_NOT_FOUND",
                    "GitHub repository or pull request was not found."
            );
        }
        if (status == HttpStatus.TOO_MANY_REQUESTS || isRateLimited(exception.getResponseHeaders())) {
            String reset = header(exception.getResponseHeaders(), "X-RateLimit-Reset", "unknown");
            return error(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "GITHUB_RATE_LIMITED",
                    "GitHub API rate limit exceeded. Reset epoch: " + reset + "."
            );
        }
        if (status == HttpStatus.FORBIDDEN) {
            return error(
                    HttpStatus.FORBIDDEN,
                    "GITHUB_FORBIDDEN",
                    "GitHub token does not have permission for this operation."
            );
        }
        return error(
                HttpStatus.BAD_GATEWAY,
                "GITHUB_API_ERROR",
                "GitHub API request failed with status " + exception.getStatusCode().value() + "."
        );
    }

    @ExceptionHandler(ResourceAccessException.class)
    public ResponseEntity<ApiErrorResponse> handleGithubUnavailable(ResourceAccessException exception) {
        return error(
                HttpStatus.GATEWAY_TIMEOUT,
                "GITHUB_UNAVAILABLE",
                "GitHub API could not be reached. Retry the request."
        );
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidRequest(IllegalArgumentException exception) {
        return error(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", exception.getMessage());
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ApiErrorResponse> handleConflict(IllegalStateException exception) {
        return error(HttpStatus.CONFLICT, "INVALID_STATE", exception.getMessage());
    }

    private boolean isRateLimited(HttpHeaders headers) {
        return headers != null && "0".equals(headers.getFirst("X-RateLimit-Remaining"));
    }

    private String header(HttpHeaders headers, String name, String fallback) {
        if (headers == null) {
            return fallback;
        }
        String value = headers.getFirst(name);
        return value == null || value.isBlank() ? fallback : value;
    }

    private ResponseEntity<ApiErrorResponse> error(HttpStatus status, String code, String message) {
        return ResponseEntity.status(status).body(ApiErrorResponse.of(code, message));
    }
}
