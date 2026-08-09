--liquibase formatted sql

--changeset ajay:platform-001
create schema if not exists platform;

create table platform.outbox_event (
    id uuid primary key,
    event_type varchar(200) not null,
    event_version integer not null check (event_version > 0),
    aggregate_type varchar(100) not null,
    aggregate_id varchar(200) not null,
    payload text not null,
    occurred_at timestamptz not null,
    published_at timestamptz null,
    publication_attempts integer not null default 0 check (publication_attempts >= 0)
);

create index ix_outbox_unpublished
    on platform.outbox_event (occurred_at, id)
    where published_at is null;

--rollback drop schema platform cascade;
