package com.coderisk.repository;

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
@RequestMapping("/api/v1/repositories")
class RepositoryController {
    private final RepositoryService repositoryService;

    RepositoryController(RepositoryService repositoryService) {
        this.repositoryService = repositoryService;
    }

    @PostMapping
    ApiResponse<RepositoryRecord> create(@Valid @RequestBody CreateRepositoryRequest request) {
        return ApiResponse.ok(repositoryService.create(request));
    }

    @GetMapping
    ApiResponse<List<RepositoryRecord>> list() {
        return ApiResponse.ok(repositoryService.list());
    }

    @GetMapping("/{repositoryId}")
    ApiResponse<RepositoryRecord> get(@PathVariable UUID repositoryId) {
        return ApiResponse.ok(repositoryService.get(repositoryId));
    }
}
