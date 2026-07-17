package com.coderisk.rag;

import com.coderisk.pullrequest.PullRequestRecord;

import java.util.List;

public interface RagRetriever {
    List<EvidenceCard> retrieveFor(PullRequestRecord pullRequest);
}
