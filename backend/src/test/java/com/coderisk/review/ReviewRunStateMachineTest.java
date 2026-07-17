package com.coderisk.review;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReviewRunStateMachineTest {

    private final ReviewRunStateMachine stateMachine = new ReviewRunStateMachine();

    @Test
    void allowsMainReviewRunPath() {
        assertThat(stateMachine.canTransition(ReviewRunStatus.PENDING, ReviewRunStatus.COLLECTING)).isTrue();
        assertThat(stateMachine.canTransition(ReviewRunStatus.COLLECTING, ReviewRunStatus.INDEXING)).isTrue();
        assertThat(stateMachine.canTransition(ReviewRunStatus.INDEXING, ReviewRunStatus.EXECUTING_CHECKS)).isTrue();
        assertThat(stateMachine.canTransition(ReviewRunStatus.EXECUTING_CHECKS, ReviewRunStatus.RETRIEVING)).isTrue();
        assertThat(stateMachine.canTransition(ReviewRunStatus.RETRIEVING, ReviewRunStatus.ANALYZING)).isTrue();
        assertThat(stateMachine.canTransition(ReviewRunStatus.ANALYZING, ReviewRunStatus.VERIFYING)).isTrue();
        assertThat(stateMachine.canTransition(ReviewRunStatus.VERIFYING, ReviewRunStatus.WAITING_HUMAN)).isTrue();
        assertThat(stateMachine.canTransition(ReviewRunStatus.WAITING_HUMAN, ReviewRunStatus.PUBLISHING)).isTrue();
        assertThat(stateMachine.canTransition(ReviewRunStatus.PUBLISHING, ReviewRunStatus.DONE)).isTrue();
    }

    @Test
    void allowsVerifierToFinishWithoutHumanApprovalWhenNoHighRiskFindingExists() {
        assertThat(stateMachine.canTransition(ReviewRunStatus.VERIFYING, ReviewRunStatus.DONE)).isTrue();
    }

    @Test
    void rejectsInvalidTransition() {
        assertThatThrownBy(() -> stateMachine.requireTransition(ReviewRunStatus.PENDING, ReviewRunStatus.DONE))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("PENDING")
                .hasMessageContaining("DONE");
    }
}
