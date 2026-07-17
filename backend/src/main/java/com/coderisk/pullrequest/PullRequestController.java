package com.coderisk.pullrequest;

import com.coderisk.common.api.ApiResponse;
import jakarta.validation.Valid;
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
class PullRequestController {
    private final PullRequestService pullRequestService;

    PullRequestController(PullRequestService pullRequestService) {
        this.pullRequestService = pullRequestService;
    }

    @PostMapping("/repositories/{repositoryId}/pull-requests/import")
    ApiResponse<PullRequestRecord> importPullRequest(
            @PathVariable UUID repositoryId,
            @Valid @RequestBody ImportPullRequestRequest request
    ) {
        return ApiResponse.ok(pullRequestService.importPullRequest(repositoryId, request.number()));
    }

    @GetMapping("/repositories/{repositoryId}/pull-requests")
    ApiResponse<List<PullRequestRecord>> listByRepository(@PathVariable UUID repositoryId) {
        return ApiResponse.ok(pullRequestService.listByRepository(repositoryId));
    }

    @GetMapping("/pull-requests/{pullRequestId}")
    ApiResponse<PullRequestRecord> get(@PathVariable UUID pullRequestId) {
        return ApiResponse.ok(pullRequestService.get(pullRequestId));
    }
}
