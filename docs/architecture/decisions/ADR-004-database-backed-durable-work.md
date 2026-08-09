# ADR-004: Start durable background work with PostgreSQL

Status: Accepted

Date: 2026-08-06

## Context

Notifications, outbox delivery, reconciliation, catalogue synchronization, and retention must survive restarts. PostgreSQL is already required, and accepted throughput does not demonstrate a need for Kafka/RabbitMQ.

## Decision

Use transactional outbox/inbox records and PostgreSQL-backed claim/lease jobs with idempotent workers. Provide combined, API, and worker runtime modes from the same application artifact. Do not add a message broker initially.

## Consequences

- State change and required event creation are atomic.
- Fewer infrastructure components and failure boundaries.
- Workers must implement locking, leases, backoff, deduplication, lag metrics, and cleanup correctly.
- Database load must be measured.

## Revisit when

Measured throughput, fan-out, retention/replay, ordering, integration topology, or database pressure justifies a broker. Preserve event contracts to reduce migration cost.
