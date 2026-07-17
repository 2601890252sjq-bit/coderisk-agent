package com.coderisk.vcs.mock;

import com.coderisk.repository.RepositoryRecord;
import com.coderisk.vcs.VcsAdapter;
import com.coderisk.vcs.VcsChangedFile;
import com.coderisk.vcs.VcsPullRequest;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
class MockGithubAdapter implements VcsAdapter {
    @Override
    public boolean supports(String provider) {
        return "github_mock".equals(provider);
    }

    @Override
    public VcsPullRequest getPullRequest(RepositoryRecord repository, int number) {
        if (number != 42) {
            throw new IllegalArgumentException("Mock PR not found: " + number);
        }

        return new VcsPullRequest(
                42,
                "Change refund state transition",
                "",
                "alice",
                "main",
                "feature/payment-refund-bypass",
                "mock-base-payment",
                "mock-head-payment",
                false,
                List.of(
                        new VcsChangedFile(
                                "src/payment/RefundService.java",
                                "modified",
                                120,
                                30,
                                "@@ -42,6 +42,11 @@ allow direct PENDING to SETTLED transition"
                        ),
                        new VcsChangedFile(
                                "src/test/java/shop/payment/RefundServiceTest.java",
                                "deleted",
                                0,
                                80,
                                "@@ deleted refund state transition regression tests"
                        )
                )
        );
    }
}
