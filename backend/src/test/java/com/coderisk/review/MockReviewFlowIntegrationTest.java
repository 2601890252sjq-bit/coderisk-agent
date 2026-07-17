package com.coderisk.review;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasItem;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class MockReviewFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void createsMockRepositoryImportsPrAndProducesRiskReport() throws Exception {
        String repositoryResponse = mockMvc.perform(post("/api/v1/repositories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "provider": "github_mock",
                                  "owner": "demo",
                                  "name": "coderisk-demo-shop",
                                  "url": "https://github.com/demo/coderisk-demo-shop",
                                  "default_branch": "main"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id", notNullValue()))
                .andExpect(jsonPath("$.data.provider").value("github_mock"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String repositoryId = JsonTestSupport.readString(repositoryResponse, "$.data.id");
        assertTableCount("repositories", 1);

        String pullRequestResponse = mockMvc.perform(post("/api/v1/repositories/{repositoryId}/pull-requests/import", repositoryId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "number": 42
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id", notNullValue()))
                .andExpect(jsonPath("$.data.number").value(42))
                .andExpect(jsonPath("$.data.title").value("Change refund state transition"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String pullRequestId = JsonTestSupport.readString(pullRequestResponse, "$.data.id");
        assertTableCount("pull_requests", 1);

        mockMvc.perform(get("/api/v1/repositories/{repositoryId}/pull-requests", repositoryId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(pullRequestId))
                .andExpect(jsonPath("$.data[0].head_sha").value("mock-head-payment"));

        String reviewRunResponse = mockMvc.perform(post("/api/v1/pull-requests/{pullRequestId}/review-runs", pullRequestId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "trigger_type": "manual"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id", notNullValue()))
                .andExpect(jsonPath("$.data.status").value("WAITING_HUMAN"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String reviewRunId = JsonTestSupport.readString(reviewRunResponse, "$.data.id");
        assertTableCount("review_runs", 1);
        assertTableCount("review_run_reports", 1);
        assertThat(jdbcTemplate.queryForObject("select count(*) from evidence_cards", Integer.class))
                .isGreaterThanOrEqualTo(4);

        mockMvc.perform(get("/api/v1/review-runs/{reviewRunId}/report", reviewRunId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.review_run_id").value(reviewRunId))
                .andExpect(jsonPath("$.data.overall_risk_level").value("CRITICAL"))
                .andExpect(jsonPath("$.data.risk_score").value(9))
                .andExpect(jsonPath("$.data.rule_hits[0].rule_id").value("high-risk-module"))
                .andExpect(jsonPath("$.data.rule_hits[1].rule_id").value("test-file-deleted"))
                .andExpect(jsonPath("$.data.rule_hits[2].rule_id").value("ci-failed"))
                .andExpect(jsonPath("$.data.rule_hits[3].rule_id").value("pr-description-empty"))
                .andExpect(jsonPath("$.data.evidence_cards[*].file_path", hasItem(containsString("payment-refund.md"))))
                .andExpect(jsonPath("$.data.evidence_cards[*].file_path", hasItem(containsString("RefundService.java"))))
                .andExpect(jsonPath("$.data.evidence_cards[*].file_path", hasItem(containsString("RefundServiceTest.java"))))
                .andExpect(jsonPath("$.data.ai_analysis.model_provider").value("spring-ai"))
                .andExpect(jsonPath("$.data.ai_analysis.model_name").value("deterministic-risk-reviewer-v1"))
                .andExpect(jsonPath("$.data.ai_analysis.conclusion", containsString("refund state transition")))
                .andExpect(jsonPath("$.data.ai_analysis.recommended_action").value("Require human approval before merge."))
                .andExpect(jsonPath("$.data.ai_analysis.suggested_tests[0]", containsString("refund transition")))
                .andExpect(jsonPath("$.data.ai_analysis.referenced_evidence_ids[0]", notNullValue()))
                .andExpect(jsonPath("$.data.agent_trace.trace_id", notNullValue()))
                .andExpect(jsonPath("$.data.agent_trace.tool_calls[0].tool_name").value("collect_pr_context"))
                .andExpect(jsonPath("$.data.agent_trace.tool_calls[0].status").value("success"))
                .andExpect(jsonPath("$.data.agent_trace.tool_calls[0].output_summary", containsString("PR #42")))
                .andExpect(jsonPath("$.data.agent_trace.tool_calls[1].tool_name").value("run_static_risk_rules"))
                .andExpect(jsonPath("$.data.agent_trace.tool_calls[1].output_summary", containsString("CRITICAL")))
                .andExpect(jsonPath("$.data.agent_trace.tool_calls[2].tool_name").value("retrieve_evidence"))
                .andExpect(jsonPath("$.data.agent_trace.tool_calls[2].output_summary", containsString("evidence cards")))
                .andExpect(jsonPath("$.data.agent_trace.tool_calls[3].tool_name").value("call_llm_reviewer"))
                .andExpect(jsonPath("$.data.agent_trace.tool_calls[3].output_summary", containsString("deterministic-risk-reviewer-v1")))
                .andExpect(jsonPath("$.data.agent_trace.tool_calls[4].tool_name").value("verify_findings"))
                .andExpect(jsonPath("$.data.agent_trace.tool_calls[4].output_summary", containsString("verified findings")))
                .andExpect(jsonPath("$.data.agent_trace.tool_calls[5].tool_name").value("build_review_report"))
                .andExpect(jsonPath("$.data.agent_trace.tool_calls[5].output_summary", containsString("WAITING_HUMAN")))
                .andExpect(jsonPath("$.data.findings[0].severity").value("CRITICAL"))
                .andExpect(jsonPath("$.data.findings[0].requires_human_approval").value(true))
                .andExpect(jsonPath("$.data.findings[0].evidence_ids[0]", notNullValue()));

        assertTableCount("findings", 5);
        assertTableCount("rejected_findings", 0);

        mockMvc.perform(get("/api/v1/review-runs/{reviewRunId}/findings", reviewRunId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(5))
                .andExpect(jsonPath("$.data[0].title", containsString("refund state transition")));

        String findingId = JsonTestSupport.readString(
                mockMvc.perform(get("/api/v1/review-runs/{reviewRunId}/findings", reviewRunId))
                        .andReturn()
                        .getResponse()
                        .getContentAsString(),
                "$.data[0].id"
        );

        mockMvc.perform(get("/api/v1/findings/{findingId}", findingId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(findingId))
                .andExpect(jsonPath("$.data.evidence[*].summary", hasItem(containsString("APPROVED before SETTLED"))));

        mockMvc.perform(get("/api/v1/review-runs/{reviewRunId}/timeline", reviewRunId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].status").value("PENDING"))
                .andExpect(jsonPath("$.data[?(@.status == 'VERIFYING')]").exists())
                .andExpect(jsonPath("$.data[?(@.status == 'WAITING_HUMAN')]").exists());

        String reportResponse = mockMvc.perform(get("/api/v1/review-runs/{reviewRunId}/report", reviewRunId))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String evidenceCardId = JsonTestSupport.readString(
                reportResponse,
                "$.data.evidence_cards[?(@.file_path == 'docs/payment-refund.md' && @.line_start == 3)].id"
        );

        mockMvc.perform(get("/api/v1/evidence-cards/{evidenceCardId}", evidenceCardId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(evidenceCardId))
                .andExpect(jsonPath("$.data.summary", containsString("APPROVED before SETTLED")))
                .andExpect(jsonPath("$.data.retrieval_reason", containsString("Spring AI vector retrieval")));

        mockMvc.perform(patch("/api/v1/findings/{findingId}/approval", findingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "approved",
                                  "approved_by": "lead-reviewer",
                                  "comment": "Publish this blocking finding."
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.approval_status").value("approved"))
                .andExpect(jsonPath("$.data.approved_by").value("lead-reviewer"));

        mockMvc.perform(post("/api/v1/findings/{findingId}/publish-comment", findingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "comment_type": "conversation"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.finding_id").value(findingId))
                .andExpect(jsonPath("$.data.published_comment_id", notNullValue()))
                .andExpect(jsonPath(
                        "$.data.published_url",
                        startsWith("https://github.com/demo/coderisk-demo-shop/pull/42#comment-")
                ));
        assertTableCount("published_comments", 1);

        mockMvc.perform(post("/api/v1/findings/{findingId}/feedback", findingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "label": "useful",
                                  "comment": "Accurate payment risk callout.",
                                  "add_to_eval_dataset": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.label").value("useful"))
                .andExpect(jsonPath("$.data.eval_case_id", notNullValue()));

        mockMvc.perform(get("/api/v1/review-runs/{reviewRunId}/feedback-summary", reviewRunId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.by_label.useful").value(1));

        assertTableCount("feedback", 1);
        assertTableCount("eval_cases", 1);

        mockMvc.perform(get("/api/v1/review-runs/{reviewRunId}", reviewRunId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DONE"));
    }

    private void assertTableCount(String tableName, int expectedCount) {
        Integer count = jdbcTemplate.queryForObject("select count(*) from " + tableName, Integer.class);
        org.assertj.core.api.Assertions.assertThat(count).isEqualTo(expectedCount);
    }
}
