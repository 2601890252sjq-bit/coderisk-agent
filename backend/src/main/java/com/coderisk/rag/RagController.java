package com.coderisk.rag;

import com.coderisk.common.api.ApiResponse;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/repositories/{repositoryId}/rag")
class RagController {
    private final RagService ragService;

    RagController(RagService ragService) {
        this.ragService = ragService;
    }

    @PostMapping("/reindex")
    ApiResponse<RagReindexResult> reindex(@PathVariable UUID repositoryId) {
        return ApiResponse.ok(ragService.reindex(repositoryId));
    }

    @PostMapping("/query")
    ApiResponse<List<EvidenceCard>> query(
            @PathVariable UUID repositoryId,
            @RequestBody RagQueryRequest request
    ) {
        return ApiResponse.ok(ragService.query(repositoryId, request));
    }
}
