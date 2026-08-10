# Travel Booking Platform

[![Continuous Integration](https://github.com/Ajay-KcodeK/travel-booking-platform/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/Ajay-KcodeK/travel-booking-platform/actions/workflows/ci.yml)

This repository is a learning-first, production-minded implementation of a hotel search and booking platform.

The project has two equal goals:

1. Build a demonstrable application suitable for a portfolio.
2. Learn how an experienced engineer discovers, designs, implements, tests, and explains a real system.

## Current status

**Phase 0: Discovery and Requirements was accepted on 2026-08-06.**

**Phase 1: Architecture and Module Design was accepted on 2026-08-09.**

**Phase 2: Implement Vertical Slice 1 is in progress** - publish a synthetic destination catalogue and expose traveller autocomplete. The chosen local toolchain is Java 21, Maven Wrapper, Liquibase, PostgreSQL, Docker Compose, and IntelliJ IDEA.

## Working principles

- Separate confirmed requirements from assumptions.
- Design failure paths as carefully as successful paths.
- Deliver in small, testable vertical slices.
- Do not expose supplier documentation, credentials, customer data, or secrets.
- Prefer a working, observable modular system over unnecessary distributed complexity.
- Record important decisions and their trade-offs.

## Phase 0 documents

- [Product vision and discovery](docs/phase-0/01-product-vision.md)
- [Requirements catalogue](docs/phase-0/02-requirements.md)
- [Scope, assumptions, risks, and open questions](docs/phase-0/03-scope-assumptions-risks.md)
- [Delivery plan and estimate](docs/phase-0/04-delivery-plan.md)
- [Learning guide and glossary](docs/phase-0/05-learning-guide.md)
- [Phase 0 review and proposed decisions](docs/phase-0/06-phase-0-review.md)
- [Pricing and discount review](docs/phase-0/07-pricing-and-discounts.md)
- [Booking reliability review](docs/phase-0/08-booking-reliability.md)
- [Security and privacy review](docs/phase-0/09-security-and-privacy.md)
- [Performance and test strategy review](docs/phase-0/10-performance-and-testing.md)
- [Phase 0 sign-off](docs/phase-0/11-phase-0-signoff.md)

## Phase 1 documents

- [System context](docs/phase-1/01-system-context.md)
- [Runtime and container architecture](docs/phase-1/02-runtime-containers.md)
- [Module boundaries and dependency rules](docs/phase-1/03-module-boundaries.md)
- [Data ownership, transactions, and events](docs/phase-1/04-data-transactions-events.md)
- [Architecture decisions and first vertical slice](docs/phase-1/05-decisions-and-first-slice.md)
- [Phase 1 sign-off](docs/phase-1/06-phase-1-signoff.md)

## Phase 2 documents

- [IntelliJ IDEA and local development setup](docs/phase-2/01-local-development.md)
- [First runnable-slice checkpoint](docs/phase-2/02-first-runtime-checkpoint.md)
- [Automated test strategy](docs/phase-2/03-automated-test-strategy.md)
- [Continuous Integration](docs/phase-2/04-continuous-integration.md)
- [Production container checkpoint](docs/phase-2/05-production-container.md)

## Run the current slice

1. Select a Java 21 SDK in IntelliJ IDEA and import `pom.xml` as a Maven project.
2. Run `docker compose up -d --wait` to start PostgreSQL and the fake supplier.
3. Run `TravelBookingApplication` in IntelliJ with the environment variable `TRAVEL_CATALOG_SYNC_ON_STARTUP=true`.
4. Open `http://localhost:8080/api/v1/destinations/autocomplete?query=Lo&limit=10`.
5. Open `http://localhost:8080/swagger-ui.html` to explore the generated API documentation.

Stop the dependencies with `docker compose down`. Do not add `-v` unless you deliberately want to delete the local PostgreSQL data volume.

To run the complete application in containers instead of IntelliJ, follow the [production container checkpoint](docs/phase-2/05-production-container.md).

### Architecture decision records

- [ADR-001: Modular monolith](docs/architecture/decisions/ADR-001-modular-monolith.md)
- [ADR-002: Module-owned data](docs/architecture/decisions/ADR-002-module-owned-data.md)
- [ADR-003: Ports and adapters](docs/architecture/decisions/ADR-003-ports-and-adapters.md)
- [ADR-004: Database-backed durable work](docs/architecture/decisions/ADR-004-database-backed-durable-work.md)
- [ADR-005: Redis is non-authoritative](docs/architecture/decisions/ADR-005-redis-non-authoritative.md)
- [ADR-006: Transactions exclude remote I/O](docs/architecture/decisions/ADR-006-transactions-exclude-remote-io.md)
- [ADR-007: Generated documents use object storage](docs/architecture/decisions/ADR-007-object-storage-documents.md)
- [ADR-008: Phase 2 technical baseline](docs/architecture/decisions/ADR-008-phase-2-technical-baseline.md)

## Source-material rule

The supplied client and vendor documents are private reference material. They must not be copied into a public portfolio repository. The implementation uses original API contracts and a generic provider adapter with synthetic mock data until legitimate test credentials are available.
