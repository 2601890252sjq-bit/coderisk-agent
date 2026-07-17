package com.coderisk.common.api;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ApiErrorResponse(
        ApiError error,
        @JsonProperty("request_id") String requestId
) {
    public static ApiErrorResponse of(String code, String message) {
        return new ApiErrorResponse(new ApiError(code, message), RequestIds.newRequestId());
    }

    public record ApiError(String code, String message) {
    }
}
