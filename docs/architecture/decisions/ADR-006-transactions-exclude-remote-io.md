# ADR-006: Do not hold database transactions across remote I/O

Status: Accepted

Date: 2026-08-06

## Context

Supplier, Stripe, email, identity, and object-storage calls can be slow or ambiguous. They cannot participate in a normal PostgreSQL rollback. Holding transactions around them consumes connections/locks and creates a false sense of atomicity.

## Decision

Use short local module transactions. Persist durable intent before an external effect and persist the known outcome afterward. Coordinate partial failures through explicit states, idempotency, compensation, reconciliation, and outbox events.

## Consequences

- Intermediate states become first-class and operable.
- More workflow/state-machine code is required.
- Crashes at every boundary can be tested and recovered.
- Local rollback never pretends to undo an external booking/payment.

## Revisit when

A local-only operation can legitimately use one transaction; this ADR still applies to remote effects. A specialized distributed protocol would require a separate justified decision.
