create table rag_chunks (
    id uuid primary key,
    repository_id uuid not null references repositories(id),
    source_type varchar(64) not null,
    source_title varchar(256) not null,
    file_path varchar(512) not null,
    line_start integer not null,
    line_end integer not null,
    content text not null,
    content_hash varchar(64) not null,
    embedding_json text not null,
    indexed_at timestamp with time zone not null default current_timestamp
);

create index idx_rag_chunks_repository_id on rag_chunks(repository_id);
create index idx_rag_chunks_file_path on rag_chunks(file_path);
create unique index idx_rag_chunks_repo_hash on rag_chunks(repository_id, content_hash);
