create table repositories (
    id uuid primary key,
    provider varchar(64) not null,
    owner_name varchar(128) not null,
    repository_name varchar(128) not null,
    url varchar(512) not null,
    default_branch varchar(128) not null,
    status varchar(32) not null,
    created_at timestamp with time zone not null default current_timestamp
);

create table pull_requests (
    id uuid primary key,
    repository_id uuid not null references repositories(id),
    pr_number integer not null,
    title varchar(512) not null,
    description text not null,
    author varchar(128) not null,
    base_branch varchar(128) not null,
    head_branch varchar(128) not null,
    base_sha varchar(128) not null,
    head_sha varchar(128) not null,
    ci_passed boolean not null,
    changed_files_json text not null,
    created_at timestamp with time zone not null default current_timestamp
);

create index idx_pull_requests_repository_id on pull_requests(repository_id);

create table review_runs (
    id uuid primary key,
    pull_request_id uuid not null references pull_requests(id),
    status varchar(64) not null,
    trigger_type varchar(64) not null,
    risk_score integer not null,
    risk_level varchar(32) not null,
    created_at timestamp with time zone not null
);

create index idx_review_runs_pull_request_id on review_runs(pull_request_id);

create table review_run_reports (
    review_run_id uuid primary key references review_runs(id),
    report_json text not null,
    created_at timestamp with time zone not null default current_timestamp
);

create table evidence_cards (
    id uuid primary key,
    source_type varchar(64) not null,
    source_title varchar(256) not null,
    file_path varchar(512) not null,
    line_start integer not null,
    line_end integer not null,
    summary text not null,
    confidence double precision not null,
    retrieval_reason text not null,
    created_at timestamp with time zone not null default current_timestamp
);

create table published_comments (
    id uuid primary key,
    provider varchar(64) not null,
    pull_request_id uuid not null references pull_requests(id),
    review_run_id uuid not null references review_runs(id),
    body text not null,
    published_at timestamp with time zone not null
);

create index idx_published_comments_review_run_id on published_comments(review_run_id);
