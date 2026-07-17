package com.coderisk.vcs;

import com.coderisk.repository.RepositoryRecord;

public interface VcsAdapter {
    boolean supports(String provider);

    VcsPullRequest getPullRequest(RepositoryRecord repository, int number);
}
