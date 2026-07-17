alter table pull_requests
    add constraint uq_pull_requests_repository_number unique (repository_id, pr_number);
