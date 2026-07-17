package com.coderisk.vcs.github;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class GithubApiClientTest {
    private MockRestServiceServer server;
    private GithubApiClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new GithubApiClient(
                builder,
                new GithubProperties("https://api.github.test", "test-token")
        );
    }

    @Test
    void fetchesPullRequestDetailsWithBearerAuthentication() {
        server.expect(requestTo("https://api.github.test/repos/octo/demo/pulls/7"))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer test-token"))
                .andExpect(header(HttpHeaders.USER_AGENT, "coderisk-agent"))
                .andRespond(withSuccess("""
                        {
                          "number": 7,
                          "title": "Protect refund transitions",
                          "body": "Require a verified transition",
                          "user": {"login": "alice"},
                          "base": {"ref": "main", "sha": "base-sha"},
                          "head": {"ref": "feature/refund", "sha": "head-sha"}
                        }
                        """, MediaType.APPLICATION_JSON));

        GithubPullRequestResponse pullRequest = client.getPullRequest("octo", "demo", 7);

        assertThat(pullRequest.number()).isEqualTo(7);
        assertThat(pullRequest.title()).isEqualTo("Protect refund transitions");
        assertThat(pullRequest.body()).isEqualTo("Require a verified transition");
        assertThat(pullRequest.user().login()).isEqualTo("alice");
        assertThat(pullRequest.base().ref()).isEqualTo("main");
        assertThat(pullRequest.base().sha()).isEqualTo("base-sha");
        assertThat(pullRequest.head().ref()).isEqualTo("feature/refund");
        assertThat(pullRequest.head().sha()).isEqualTo("head-sha");
        server.verify();
    }

    @Test
    void fetchesEveryChangedFilePage() {
        server.expect(requestTo("https://api.github.test/repos/octo/demo/pulls/7/files?per_page=100&page=1"))
                .andRespond(withSuccess("""
                        [{
                          "filename": "src/payment/RefundService.java",
                          "status": "modified",
                          "additions": 12,
                          "deletions": 3,
                          "patch": "@@ refund transition"
                        }]
                        """, MediaType.APPLICATION_JSON).header(
                                HttpHeaders.LINK,
                                "<https://api.github.test/repos/octo/demo/pulls/7/files?per_page=100&page=2>; rel=\"next\""
                        ));
        server.expect(requestTo("https://api.github.test/repos/octo/demo/pulls/7/files?per_page=100&page=2"))
                .andRespond(withSuccess("""
                        [{
                          "filename": "src/test/RefundServiceTest.java",
                          "status": "removed",
                          "additions": 0,
                          "deletions": 20,
                          "patch": null
                        }]
                        """, MediaType.APPLICATION_JSON));

        List<GithubChangedFileResponse> files = client.getChangedFiles("octo", "demo", 7);

        assertThat(files)
                .extracting(GithubChangedFileResponse::filename)
                .containsExactly(
                        "src/payment/RefundService.java",
                        "src/test/RefundServiceTest.java"
                );
        assertThat(files.get(1).status()).isEqualTo("removed");
        assertThat(files.get(1).patch()).isNull();
        server.verify();
    }

    @Test
    void createsPullRequestConversationComment() {
        server.expect(requestTo("https://api.github.test/repos/octo/demo/issues/7/comments"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("""
                        {"body":"## CodeRisk Agent\\n\\nApproved finding"}
                        """))
                .andRespond(withSuccess("""
                        {
                          "id": 98765,
                          "html_url": "https://github.com/octo/demo/pull/7#issuecomment-98765"
                        }
                        """, MediaType.APPLICATION_JSON));

        GithubCommentResponse comment = client.createPullRequestComment(
                "octo",
                "demo",
                7,
                "## CodeRisk Agent\n\nApproved finding"
        );

        assertThat(comment.id()).isEqualTo(98765L);
        assertThat(comment.htmlUrl())
                .isEqualTo("https://github.com/octo/demo/pull/7#issuecomment-98765");
        server.verify();
    }
}
