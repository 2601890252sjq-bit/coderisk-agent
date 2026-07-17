package com.coderisk.review;

import com.coderisk.common.api.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
class ReviewRunController {
    private final ReviewRunService reviewRunService;

    ReviewRunController(ReviewRunService reviewRunService) {
        this.reviewRunService = reviewRunService;
    }

    @PostMapping("/pull-requests/{pullRequestId}/review-runs")
    ApiResponse<ReviewRunRecord> create(
            @PathVariable UUID pullRequestId,
            @RequestBody CreateReviewRunRequest request
    ) {
        return ApiResponse.ok(reviewRunService.create(pullRequestId, request));
    }

    @GetMapping("/review-runs/{reviewRunId}")
    ApiResponse<ReviewRunRecord> get(@PathVariable UUID reviewRunId) {
        return ApiResponse.ok(reviewRunService.get(reviewRunId));
    }

    @GetMapping("/review-runs/{reviewRunId}/report")
    ApiResponse<ReviewRunReport> getReport(@PathVariable UUID reviewRunId) {
        return ApiResponse.ok(reviewRunService.getReport(reviewRunId));
    }

    @GetMapping("/review-runs/{reviewRunId}/timeline")
    ApiResponse<List<ReviewRunStatusEvent>> getTimeline(@PathVariable UUID reviewRunId) {
        return ApiResponse.ok(reviewRunService.getTimeline(reviewRunId));
    }

    @PostMapping("/review-runs/{reviewRunId}/approval")
    ApiResponse<ReviewApprovalResult> approve(
            @PathVariable UUID reviewRunId,
            @RequestBody ApproveReviewRunRequest request
    ) {
        return ApiResponse.ok(reviewRunService.approve(reviewRunId, request));
    }
}
