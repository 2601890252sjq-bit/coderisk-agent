alter table findings add column approved_by varchar(128);
alter table findings add column approved_at timestamp with time zone;
alter table findings add column approval_comment text;

alter table published_comments add column finding_id uuid references findings(id);

create table review_run_status_events (
    id uuid primary key,
    review_run_id uuid not null references review_runs(id),
    status varchar(64) not null,
    created_at timestamp with time zone not null default current_timestamp
);

create index idx_review_run_status_events_review_run_id on review_run_status_events(review_run_id);

create table feedback (
    id uuid primary key,
    finding_id uuid not null references findings(id),
    label varchar(64) not null,
    comment text not null,
    add_to_eval_dataset boolean not null,
    eval_case_id uuid,
    created_at timestamp with time zone not null default current_timestamp
);

create index idx_feedback_finding_id on feedback(finding_id);

create table eval_cases (
    id uuid primary key,
    review_run_id uuid references review_runs(id),
    finding_id uuid references findings(id),
    notes text not null,
    created_at timestamp with time zone not null default current_timestamp
);
