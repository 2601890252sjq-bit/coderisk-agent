package com.coderisk.rag;

import com.coderisk.common.api.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/evidence-cards")
class EvidenceCardController {
    private final EvidenceCardService evidenceCardService;

    EvidenceCardController(EvidenceCardService evidenceCardService) {
        this.evidenceCardService = evidenceCardService;
    }

    @GetMapping("/{evidenceCardId}")
    ApiResponse<EvidenceCard> get(@PathVariable UUID evidenceCardId) {
        return ApiResponse.ok(evidenceCardService.get(evidenceCardId));
    }
}
