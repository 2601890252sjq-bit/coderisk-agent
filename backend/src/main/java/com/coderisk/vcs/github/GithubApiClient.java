package com.coderisk.vcs.github;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class GithubApiClient {
    private static final String API_VERSION = "2022-11-28";
    private static final Pattern NEXT_LINK = Pattern.compile("<([^>]+)>;\\s*rel=\"next\"");
    private static final ParameterizedTypeReference<List<GithubChangedFileResponse>> CHANGED_FILE_LIST =
            new ParameterizedTypeReference<>() {
            };

    private final String apiBaseUrl;
    private final RestClient restClient;

    public GithubApiClient(RestClient.Builder builder, GithubProperties properties) {
        this.apiBaseUrl = properties.apiBaseUrl().replaceAll("/+$", "");
        RestClient.Builder configuredBuilder = builder
                .baseUrl(apiBaseUrl)
                .defaultHeader(HttpHeaders.ACCEPT, "application/vnd.github+json")
                .defaultHeader(HttpHeaders.USER_AGENT, "coderisk-agent")
                .defaultHeader("X-GitHub-Api-Version", API_VERSION);

        if (properties.token() != null && !properties.token().isBlank()) {
            configuredBuilder.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + properties.token());
        }

        this.restClient = configuredBuilder.build();
    }

    public GithubPullRequestResponse getPullRequest(String owner, String repository, int number) {
        return restClient.get()
                .uri("/repos/{owner}/{repository}/pulls/{number}", owner, repository, number)
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(GithubPullRequestResponse.class);
    }

    public List<GithubChangedFileResponse> getChangedFiles(String owner, String repository, int number) {
        List<GithubChangedFileResponse> files = new ArrayList<>();
        URI nextPage = URI.create(String.format(
                "%s/repos/%s/%s/pulls/%d/files?per_page=100&page=1",
                apiBaseUrl,
                owner,
                repository,
                number
        ));

        while (nextPage != null) {
            ResponseEntity<List<GithubChangedFileResponse>> response = restClient.get()
                    .uri(nextPage)
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .toEntity(CHANGED_FILE_LIST);

            if (response.getBody() != null) {
                files.addAll(response.getBody());
            }
            nextPage = nextPage(response.getHeaders().getFirst(HttpHeaders.LINK));
        }

        return List.copyOf(files);
    }

    public GithubCommentResponse createPullRequestComment(
            String owner,
            String repository,
            int number,
            String body
    ) {
        return restClient.post()
                .uri("/repos/{owner}/{repository}/issues/{number}/comments", owner, repository, number)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("body", body))
                .retrieve()
                .body(GithubCommentResponse.class);
    }

    private URI nextPage(String linkHeader) {
        if (linkHeader == null || linkHeader.isBlank()) {
            return null;
        }
        Matcher matcher = NEXT_LINK.matcher(linkHeader);
        return matcher.find() ? URI.create(matcher.group(1)) : null;
    }
}
