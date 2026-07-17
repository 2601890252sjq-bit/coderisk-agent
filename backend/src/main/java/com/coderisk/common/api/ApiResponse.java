package com.coderisk.common.api;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ApiResponse<T>(
        T data,
        @JsonProperty("request_id") String requestId
) {
    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(data, RequestIds.newRequestId());
    }
}
