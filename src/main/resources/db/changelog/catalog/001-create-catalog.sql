--liquibase formatted sql

--changeset ajay:catalog-001
create schema if not exists catalog;

create table catalog.catalog_version (
    id uuid primary key,
    supplier_version varchar(100) not null unique,
    status varchar(20) not null check (status in ('STAGED', 'PUBLISHED', 'SUPERSEDED')),
    created_at timestamptz not null,
    published_at timestamptz null,
    destination_count integer not null default 0 check (destination_count >= 0),
    version bigint not null default 0
);

create table catalog.destination (
    id uuid primary key,
    public_id uuid not null,
    catalog_version_id uuid not null references catalog.catalog_version(id),
    supplier_id varchar(100) not null,
    type varchar(20) not null check (type in ('CITY', 'REGION', 'AIRPORT')),
    display_name varchar(410) not null,
    normalized_name varchar(410) not null,
    country_code char(2) not null,
    unique (catalog_version_id, supplier_id),
    unique (catalog_version_id, public_id)
);

create index ix_destination_autocomplete
    on catalog.destination (catalog_version_id, normalized_name text_pattern_ops, display_name);

create table catalog.active_catalog (
    id integer primary key check (id = 1),
    catalog_version_id uuid not null unique references catalog.catalog_version(id),
    updated_at timestamptz not null,
    version bigint not null default 0
);

--rollback drop schema catalog cascade;
