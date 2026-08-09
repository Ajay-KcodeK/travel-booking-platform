# ADR-002: Use one PostgreSQL database with module-owned schemas

Status: Accepted

Date: 2026-08-06

## Context

The MVP needs relational constraints, transactions, auditability, querying, and durable workflows. Separate databases per module would add operational and consistency complexity, while shared tables/entities would destroy module ownership.

## Decision

Use one PostgreSQL database initially. Each module owns its schema, migrations, tables, entities, repositories, and writes. Other modules use published APIs/events. Cross-module JPA relationships and direct table access are forbidden; cross-schema foreign keys require a new explicit decision.

## Consequences

- One database is simpler to operate and back up.
- Ownership remains visible and supports later extraction.
- Cross-module reporting uses APIs or projections rather than unrestricted SQL joins in business code.
- Typed foreign identities and events require deliberate consistency handling.

## Revisit when

Independent deployment, isolation, scale, regulatory boundaries, or database workload prove that a module needs a separate datastore.
