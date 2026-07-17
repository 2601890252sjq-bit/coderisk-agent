package com.coderisk.pullrequest;

import com.coderisk.persistence.PullRequestJdbcStore;
import com.coderisk.repository.RepositoryRecord;
import com.coderisk.repository.RepositoryService;
import com.coderisk.vcs.VcsAdapter;
import com.coderisk.vcs.VcsAdapterRegistry;
import com.coderisk.vcs.VcsPullRequest;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PullRequestServiceTest {

    @Test
    void reusesExistingIdentityWhenPullRequestIsImportedAgain() {
        RepositoryService repositoryService = mock(RepositoryService.class);
        VcsAdapterRegistry adapterRegistry = mock(VcsAdapterRegistry.class);
        PullRequestJdbcStore store = mock(PullRequestJdbcStore.class);
        VcsAdapter adapter = mock(VcsAdapter.class);
        UUID repositoryId = UUID.randomUUID();
        UUID existingId = UUID.randomUUID();
        RepositoryRecord repository = new RepositoryRecord(
                repositoryId,
                "github",
                "octo",
                "demo",
                "https://github.com/octo/demo",
                "main",
                "active"
        );
        PullRequestRecord existing = new PullRequestRecord(
                existingId,
                repositoryId,
                7,
                "Old title",
                "",
                "alice",
                "main",
                "feature",
                "old-base",
                "old-head",
                true,
                List.of()
        );
        when(repositoryService.get(repositoryId)).thenReturn(repository);
        when(adapterRegistry.getAdapter("github")).thenReturn(adapter);
        when(adapter.getPullRequest(repository, 7)).thenReturn(new VcsPullRequest(
                7,
                "Updated title",
                "Updated body",
                "alice",
                "main",
                "feature",
                "new-base",
                "new-head",
                true,
                List.of()
        ));
        when(store.findByRepositoryAndNumber(repositoryId, 7)).thenReturn(Optional.of(existing));
        PullRequestService service = new PullRequestService(repositoryService, adapterRegistry, store);

        PullRequestRecord imported = service.importPullRequest(repositoryId, 7);

        assertThat(imported.id()).isEqualTo(existingId);
        assertThat(imported.title()).isEqualTo("Updated title");
        assertThat(imported.headSha()).isEqualTo("new-head");
        verify(store).upsert(imported);
    }
}
