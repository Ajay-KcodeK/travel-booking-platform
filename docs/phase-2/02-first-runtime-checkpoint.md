# Phase 2 checkpoint: first runnable slice

Date: 2026-08-09

## Demonstrated flow

1. Java 21 starts the Spring Boot application.
2. Liquibase reads its changelog history and applies only pending changesets.
3. Hibernate validates that the migrated schema matches the JPA model.
4. The startup synchronizer fetches a controlled catalog from the fake supplier.
5. Catalog validation completes before publication begins.
6. A database transaction stages the catalog, switches the active pointer, and inserts an outbox event.
7. The autocomplete API reads only from the active catalog version.

## Verified evidence

- The clean Maven build compiled 43 source files with Java release 21.
- Spring Modulith's architecture verification test passed.
- PostgreSQL 18.4 and the supplier mock reported healthy.
- Liquibase retained two applied changesets and subsequently applied only `catalog-002`.
- Hibernate schema validation passed after the corrective migration.
- Startup published one active catalog containing three destinations and one outbox event.
- Query `Lo` returned London and Londonderry with HTTP 200 and catalog version `synthetic-v1`.
- Query `L` returned HTTP 400 as `application/problem+json` because two characters are required.
- Both success and error responses included an `X-Correlation-ID` header.

## Defects discovered through runtime verification

### PostgreSQL 18 volume layout

PostgreSQL 18's container image expects the persistent volume at `/var/lib/postgresql`, not the older `/var/lib/postgresql/data` location. The health check prevented the application from starting against a broken database dependency.

### Migration-to-entity mismatch

The original migration declared `country_code` as `char(2)`, while JPA expected `varchar(2)`. Hibernate's `validate` mode stopped startup. Because Liquibase had recorded the original changeset, the correction was made as the new `catalog-002` changeset rather than rewriting applied history.

### Spring Boot 4 and Jackson 3

The outbox writer initially imported Jackson 2's `com.fasterxml.jackson.databind.ObjectMapper`. Spring Boot 4 auto-configures Jackson 3 under `tools.jackson.databind.ObjectMapper`; using the current type allowed the application to use Boot's configured mapper rather than creating a second legacy mapper.

## Professional lessons

- A successful compile is necessary but does not prove the application can start.
- A running container is not the same as a ready dependency; use health checks.
- Let migrations create schemas and let Hibernate independently validate them.
- Never silently edit a changeset already applied to a shared environment; add a forward fix.
- Verify both successful and invalid API requests.
- Persist integration events in the same transaction as the business state when reliability requires atomicity.

## Current limitation

The checkpoint has architecture verification and manual end-to-end evidence, but it does not yet have the full automated test pyramid. Unit, repository integration, supplier-contract, controller, and complete end-to-end tests are the next implementation work.
