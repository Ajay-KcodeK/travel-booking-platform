--liquibase formatted sql

--changeset ajay:catalog-002
alter table catalog.destination
    alter column country_code type varchar(2);

--rollback alter table catalog.destination alter column country_code type char(2);
