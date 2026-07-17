package com.coderisk.feedback;

import com.fasterxml.jackson.annotation.JsonProperty;

public record SubmitFeedbackRequest(
        String label,
        String comment,
        @JsonProperty("add_to_eval_dataset") boolean addToEvalDataset
) {
}
