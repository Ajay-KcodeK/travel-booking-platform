# Phase 1 Sign-off

Status: Complete

Accepted: 2026-08-09

## 1. Accepted architecture baseline

Phase 1 accepts:

- the system context, people, external systems, trust boundaries, and sources of truth;
- one Spring Boot modular-monolith deployable with optional API/worker runtime modes;
- PostgreSQL as the system of record with module-owned schemas and migrations;
- Redis as disposable/non-authoritative cache infrastructure;
- S3-compatible object storage for generated documents;
- PostgreSQL-backed outbox/inbox and durable workers without an initial message broker;
- business module responsibilities, public APIs, allowed dependencies, and forbidden coupling;
- provider ports/adapters and provider-model isolation;
- short module-local transactions that never surround remote I/O;
- explicit command/query/event semantics, idempotency, concurrency, and consistency rules;
- seven accepted Architecture Decision Records;
- destination catalogue publication plus autocomplete as Vertical Slice 1.

## 2. Consistency audit

| Check | Result |
|---|---|
| System context external dependencies appear in the runtime view | Passed |
| Runtime containers support accepted security/reliability/performance needs | Passed |
| Module dependencies are directional and cycle-free by design | Passed |
| Data ownership matches module responsibilities | Passed |
| Redis is not required for correctness in Slice 1 | Passed |
| Remote supplier call is outside catalogue publication transaction | Passed |
| Active catalogue publication and outbox fact can commit atomically | Passed |
| Failed import preserves the previous active catalogue | Passed |
| First slice exercises a real provider adapter and public API | Passed |
| First slice avoids prematurely scaffolding unused modules | Passed |
| Supplier proprietary models/content remain outside public portfolio contracts | Passed |
| Architecture can be enforced and tested, not only documented | Passed |

## 3. Vertical Slice 1 outcome

After a valid synthetic supplier catalogue is synchronized and atomically published, a traveller can request destination autocomplete and receive a stable public result such as `London, United Kingdom`.

The slice proves:

- application bootstrap and local runtime;
- module and adapter boundaries;
- PostgreSQL migrations and real integration tests;
- staged import and atomic visible-version switching;
- outbox creation in the publication transaction;
- search-to-catalogue public module API use;
- public validation/error/OpenAPI behavior;
- observability and architecture verification;
- reproducible development instructions.

## 4. Decisions intentionally deferred to Phase 2 kickoff

These choices were not needed to approve the architecture and must be verified against current official support before implementation:

- exact Java and Spring Boot versions;
- Maven versus Gradle;
- Flyway versus Liquibase;
- exact Spring Modulith/ArchUnit versions and how both are divided or combined;
- PostgreSQL container/version for the local test baseline;
- HTTP client and controlled supplier mock technology;
- OpenAPI integration library;
- structured logging/correlation implementation;
- test coverage/reporting plugins;
- exact root Java package and public identifier format.

Selection criteria are maintainability, current official support, compatibility, reproducibility, learning value, and the smallest set that satisfies the accepted slice. We will not choose dependencies merely because they are popular.

## 5. Phase 2 implementation gates

Before generating the project:

1. Verify current supported versions from official primary sources.
2. Record the implementation technology decision(s) as new ADRs.
3. Confirm required local tools or use wrapper/container alternatives.
4. Initialize source control intentionally and exclude credentials/generated/runtime data.
5. Create only the modules and infrastructure needed by Vertical Slice 1.
6. Implement from acceptance tests and domain behavior outward.

## 6. Phase 1 exit result

Phase 1 is complete. Architecture documentation is sufficiently detailed to begin implementation without guessing module ownership, transaction boundaries, failure behavior, or the slice's definition of done.

Later discoveries may change architecture through a new/superseding ADR and impact analysis. Accepted historical decisions are not silently rewritten.
