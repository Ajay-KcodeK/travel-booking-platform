# ADR-005: Keep Redis non-authoritative

Status: Accepted

Date: 2026-08-06

## Context

Availability and catalogue queries benefit from low-latency caching, but bookings, payments, idempotency, promotions, and durable work cannot be lost when cache data expires or Redis is flushed.

## Decision

Use Redis for disposable caches, bounded rate-limit counters, and explicitly safe ephemeral coordination only. PostgreSQL remains authoritative for all business state and booking/cancellation idempotency.

## Consequences

- Redis can be rebuilt without business-data restoration.
- Cache-loss behavior must be capacity-limited to avoid overwhelming suppliers.
- Some operations may degrade on Redis outage rather than fail completely.
- Cache ownership, keys, TTLs, serialization, invalidation, and metrics require design/tests.

## Revisit when

A use case requires different latency/availability semantics and can prove its durability and reconciliation model explicitly.
