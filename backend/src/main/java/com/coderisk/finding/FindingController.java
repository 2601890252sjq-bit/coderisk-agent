package com.coderisk.feedback;

import com.coderisk.approval.ApprovalService;
import com.coderisk.approval.ApproveFindingRequest;
import com.coderisk.approval.FindingApprovalResult;
import com.coderisk.approval.PublishFindingCommentRequest;
import com.coderisk.approval.PublishFindingCommentResult;
import com.coderisk.common.api.ApiResponse;
import com.coderisk.finding.FindingDetail;
import com.coderisk.finding.FindingRecord;
import com.coderisk.finding.FindingService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
class FindingController {
    private final FindingService findingService;
    private final ApprovalService approvalService;
    private final FeedbackService feedbackService;

    FindingController(
            FindingService findingService,
            ApprovalService approvalService,
            FeedbackService feedbackService
    ) {
        this.findingService = findingService;
        this.approvalService = approvalService;
        this.feedbackService = feedbackService;
    }

    @GetMapping("/review-runs/{reviewRunId}/findings")
    ApiResponse<List<FindingRecord>> listByReviewRun(@PathVariable UUID reviewRunId) {
        return ApiResponse.ok(findingService.listByReviewRun(reviewRunId));
    }

    @GetMapping("/findings/{findingId}")
    ApiResponse<FindingDetail> get(@PathVariable UUID findingId) {
        return ApiResponse.ok(findingService.getDetail(findingId));
    }

    @PatchMapping("/findings/{findingId}/approval")
    ApiResponse<FindingApprovalResult> approve(
            @PathVariable UUID findingId,
            @RequestBody ApproveFindingRequest request
    ) {
        return ApiResponse.ok(approvalService.updateFindingApproval(findingId, request));
    }

    @PostMapping("/findings/{findingId}/publish-comment")
    ApiResponse<PublishFindingCommentResult> publishComment(
            @PathVariable UUID findingId,
            @RequestBody(required = false) PublishFindingCommentRequest request
    ) {
        PublishFindingCommentRequest body = request == null
                ? new PublishFindingCommentRequest("conversation", null)
                : request;
        return ApiResponse.ok(approvalService.publishFindingComment(findingId, body));
    }

    @PostMapping("/findings/{findingId}/feedback")
    ApiResponse<FeedbackRecord> submitFeedback(
            @PathVariable UUID findingId,
            @RequestBody SubmitFeedbackRequest request
    ) {
        return ApiResponse.ok(feedbackService.submit(findingId, request));
    }

    @GetMapping("/review-runs/{reviewRunId}/feedback-summary")
    ApiResponse<FeedbackSummary> feedbackSummary(@PathVariable UUID reviewRunId) {
        return ApiResponse.ok(feedbackService.summarize(reviewRunId));
    }
}
