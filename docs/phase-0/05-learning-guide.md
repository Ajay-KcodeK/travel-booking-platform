# Learning Guide and Glossary

## 1. How we will work together

You are expected to ask questions, but you are not expected to know which questions exist. At each step I will point out:

- what problem we are solving;
- why it matters in a real business;
- common beginner shortcuts and their consequences;
- alternatives and trade-offs;
- how we will prove the result works;
- how to explain the work honestly on a resume or in an interview.

We will not paste a completed application and call that learning. Each meaningful component will connect a requirement to a design decision, implementation, test, and operational signal.

## 2. First lesson: discovery is engineering

Writing code before clarifying this project would create expensive rework. “Booking endpoint” sounds small, but it hides price agreement, payment ordering, duplicate submission, supplier timeouts, cancellation rules, notifications, privacy, and reconciliation.

A senior engineer makes uncertainty visible. Statements should be labelled as:

- **Requirement** - behavior the product must provide.
- **Assumption** - a temporary belief used to keep moving.
- **Constraint** - a boundary we cannot freely change.
- **Decision** - a chosen option with reasons and consequences.
- **Risk** - an uncertain event that could harm delivery or operation.
- **Open question** - missing information with an owner or decision date.

## 3. Essential glossary

| Term | Plain-language meaning |
|---|---|
| Availability | Live information about rooms/rates that may be bookable for selected dates and guests |
| Static data | Supplier catalogue/reference data such as destinations, hotels, facilities, images, and room types; it changes less often but is not truly static |
| Net price | Supplier cost before our commercial adjustments |
| Markup | Amount added to a supplier price to create revenue |
| Booking fee | A separate fixed or calculated charge |
| Promotion/discount | Rule that reduces an eligible price |
| Idempotency | Repeating the same request has one intended effect, preventing duplicate bookings or charges |
| Reconciliation | Checking an external provider after an uncertain outcome and repairing local state |
| Retry | Reattempting a failed operation; safe only when the failure and operation permit it |
| Timeout | We stopped waiting; it does not prove the provider did nothing |
| Cache | A faster temporary copy; it is not the authoritative system of record |
| Cache key | Canonical identity of inputs whose output may be reused |
| TTL | How long a cached value remains eligible for reuse |
| Adapter | Code that isolates a specific external provider from our business model |
| Domain model | Business concepts and rules represented independently from web/database/provider formats |
| State machine | Explicit allowed states and transitions for a process such as a booking |
| Vertical slice | A small feature completed end to end across API, rules, storage/integration, tests, and operations |
| Contract test | Verification that two systems agree on request and response behavior |
| Load test | Measurement under defined traffic; not just “sending many requests” |
| PII | Personally identifiable information such as guest name, email, or phone number |
| Audit trail | Tamper-resistant record of important actions and changes |
| Modular monolith | One deployable application with enforced internal module boundaries |

## 4. Portfolio integrity

Good resume wording describes evidence, not inflated claims. Later we can truthfully say things such as:

> Designed and implemented a hotel booking backend using Spring Boot, PostgreSQL, and Redis, with provider adapters, idempotent booking workflows, promotion rules, scheduled catalogue synchronization, Testcontainers integration tests, and measured load-test results.

We will include only technologies and outcomes that the finished repository actually demonstrates.

## 5. Knowledge checks before Phase 1

By the end of Phase 0, you should be able to explain:

1. Why a timeout is not the same as a failed booking.
2. Why supplier DTOs should not become our public API or database model.
3. Why cache keys must include every price-affecting search input.
4. Why money needs explicit currency, decimal arithmetic, and rounding rules.
5. Why “unit tests included” is not enough for an integration-heavy system.
6. Why scope, estimate, price, and delivery date are related but distinct negotiations.
