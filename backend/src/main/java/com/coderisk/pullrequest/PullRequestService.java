package com.coderisk.pullrequest;

import com.coderisk.persistence.PullRequestJdbcStore;
import com.coderisk.repository.RepositoryRecord;
import com.coderisk.repository.RepositoryService;
import com.coderisk.vcs.VcsAdapter;
import com.coderisk.vcs.VcsAdapterRegistry;
import com.coderisk.vcs.VcsPullRequest;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class PullRequestService {
    private final RepositoryService repositoryService;
    private final VcsAdapterRegistry vcsAdapterRegistry;
    private final PullRequestJdbcStore pullRequestStore;

    public PullRequestService(
            RepositoryService repositoryService,
            VcsAdapterRegistry vcsAdapterRegistry,
            PullRequestJdbcStore pullRequestStore
    ) {
        this.repositoryService = repositoryService;
        this.vcsAdapterRegistry = vcsAdapterRegistry;
        this.pullRequestStore = pullRequestStore;
    }

    public PullRequestRecord importPullRequest(UUID repositoryId, int number) {
        RepositoryRecord repository = repositoryService.get(repositoryId);
        VcsAdapter adapter = vcsAdapterRegistry.getAdapter(repository.provider());
        VcsPullRequest vcsPullRequest = adapter.getPullRequest(repository, number);
        UUID pullRequestId = pullRequestStore.findByRepositoryAndNumber(repositoryId, number)
                .map(PullRequestRecord::id)
                .orElseGet(UUID::randomUUID);

        PullRequestRecord pullRequest = new PullRequestRecord(
                pullRequestId,
                repositoryId,
                vcsPullRequest.number(),
                vcsPullRequest.title(),
                vcsPullRequest.description(),
                vcsPullRequest.author(),
                vcsPullRequest.baseBranch(),
                vcsPullRequest.headBranch(),
                vcsPullRequest.baseSha(),
                vcsPullRequest.headSha(),
                vcsPullRequest.ciPassed(),
                vcsPullRequest.changedFiles()
        );
        pullRequestStore.upsert(pullRequest);
        return pullRequest;
    }

    public PullRequestRecord get(UUID pullRequestId) {
        return pullRequestStore.get(pullRequestId);
    }

    public List<PullRequestRecord> listByRepository(UUID repositoryId) {
        return pullRequestStore.listByRepository(repositoryId);
    }
}
