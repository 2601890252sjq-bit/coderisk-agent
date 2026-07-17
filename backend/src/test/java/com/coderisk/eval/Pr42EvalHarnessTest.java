package com.coderisk.eval;

import com.coderisk.pullrequest.PullRequestRecord;
import com.coderisk.pullrequest.PullRequestService;
import com.coderisk.repository.CreateRepositoryRequest;
import com.coderisk.repository.RepositoryRecord;
import com.coderisk.repository.RepositoryService;
import com.coderisk.review.CreateReviewRunRequest;
import com.coderisk.review.ReviewRunRecord;
import com.coderisk.review.ReviewRunReport;
import com.coderisk.review.ReviewRunService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class Pr42EvalHarnessTest {

    @Autowired
    private RepositoryService repositoryService;

    @Autowired
    private PullRequestService pullRequestService;

    @Autowired
    private ReviewRunService reviewRunService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void matchesPr42GoldenReview() throws IOException {
        GoldenReview golden = loadGoldenReview();
        RepositoryRecord repository = repositoryService.create(new CreateRepositoryRequest(
                "github_mock",
                "eval",
                "coderisk-demo-shop",
                "https://github.com/eval/coderisk-demo-shop",
                "main"
        ));
        PullRequestRecord pullRequest = pullRequestService.importPullRequest(repository.id(), 42);
        ReviewRunRecord reviewRun =
                reviewRunService.create(pullRequest.id(), new CreateReviewRunRequest("eval"));
        ReviewRunReport report = reviewRunService.getReport(reviewRun.id());

        assertThat(report.overallRiskLevel().name()).isEqualTo(golden.riskLevel());
        assertThat(report.riskScore()).isEqualTo(golden.riskScore());
        assertThat(report.findings()).hasSize(golden.findingCount());
        assertThat(report.ruleHits())
                .extracting(hit -> hit.ruleId())
                .containsExactlyElementsOf(golden.ruleIds());
        assertThat(report.agentTrace().toolCalls())
                .extracting(call -> call.toolName())
                .containsExactlyElementsOf(golden.toolCalls());
    }

    private GoldenReview loadGoldenReview() throws IOException {
        try (InputStream input = getClass().getResourceAsStream("/eval/pr42-golden.json")) {
            if (input == null) {
                throw new IllegalStateException("Missing eval fixture: /eval/pr42-golden.json");
            }
            return objectMapper.readValue(input, GoldenReview.class);
        }
    }

    private record GoldenReview(
            String riskLevel,
            int riskScore,
            int findingCount,
            List<String> ruleIds,
            List<String> toolCalls
    ) {
    }
}
