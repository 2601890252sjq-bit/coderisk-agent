package com.coderisk.pullrequest;

import jakarta.validation.constraints.Positive;

public record ImportPullRequestRequest(@Positive int number) {
}
