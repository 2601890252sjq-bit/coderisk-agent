package com.coderisk.health;

import com.coderisk.common.api.ApiResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;

@RestController
@RequestMapping("/api/v1/health")
class HealthController {
    private final String apiVersion;

    HealthController(@Value("${coderisk.api-version}") String apiVersion) {
        this.apiVersion = apiVersion;
    }

    @GetMapping
    ApiResponse<HealthResponse> getHealth() {
        return ApiResponse.ok(new HealthResponse("ok", apiVersion, OffsetDateTime.now()));
    }

    record HealthResponse(String status, String version, OffsetDateTime time) {
    }
}
