create table findings (
    id uuid primary key,
    review_run_id uuid not null references review_runs(id),
    title varchar(512) not null,
    severity varchar(32) not null,
    category varchar(64) not null,
    description text not null,
    recommendation text not null,
    confidence double precision not null,
    approval_status varchar(32) not null,
    affected_files_json text not null,
    requires_human_approval boolean not null,
    published_comment_id uuid,
    created_at timestamp with time zone not null default current_timestamp
);

create index idx_findings_review_run_id on findings(review_run_id);

create table finding_evidence (
    finding_id uuid not null references findings(id),
    evidence_card_id uuid not null references evidence_cards(id),
    primary key (finding_id, evidence_card_id)
);

create table rejected_findings (
    id uuid primary key,
    review_run_id uuid not null references review_runs(id),
    title varchar(512) not null,
    severity varchar(32) not null,
    category varchar(64) not null,
    description text not null,
    recommendation text not null,
    confidence double precision not null,
    rejection_reason text not null,
    affected_files_json text not null,
    evidence_ids_json text not null,
    created_at timestamp with time zone not null default current_timestamp
);

create index idx_rejected_findings_review_run_id on rejected_findings(review_run_id);
