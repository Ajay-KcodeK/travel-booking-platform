# Performance and Test Strategy Review

Status: Accepted on 2026-08-06

## 1. What “scalable” means here

Scalability is not a framework, Redis, microservices, or a sentence in a proposal. It means the system meets defined throughput, latency, correctness, and recovery targets under a documented workload and environment.

Performance results are valid only when reported with:

- application version/commit;
- machine/container resources;
- database and cache configuration;
- dataset size;
- supplier/payment latency and failure simulation;
- workload mix, concurrency, duration, and cache-hit ratio;
- warm-up policy;
- percentile latency, throughput, errors, saturation, and business-correctness checks.

## 2. Service-level indicators

We measure:

- request rate and concurrent work;
- p50, p95, and p99 latency (not only averages);
- technical and business error rates;
- cache hit/miss rate and stale/expired entries;
- supplier and payment dependency latency/error rate;
- database pool usage, slow queries, and lock waits;
- JVM heap, garbage collection, CPU, and thread saturation;
- booking reconciliation/outbox queue age and completion rate;
- static import throughput, rejected records, duration, and memory use;
- duplicate external effects, which must remain zero.

## 3. Proposed portfolio targets

These are testable MVP targets on a documented local/container test environment. They are not promises for unknown production infrastructure or a real supplier.

### Read/search traffic

| Operation | Workload | Target |
|---|---|---|
| Destination autocomplete | 100 requests/second for 10 minutes | p95 <= 150 ms; p99 <= 300 ms; < 0.5% server errors |
| Cached availability | 50 requests/second, 100 concurrent users, 15 minutes | p95 <= 400 ms; p99 <= 800 ms; < 1% server errors |
| Supplier-backed availability | Mock supplier latency 500-1,500 ms; 15 requests/second | application overhead p95 <= 250 ms; total p95 <= 2 seconds under the defined distribution |
| Property details | 25 requests/second, mixed cache | cached p95 <= 300 ms; supplier-backed total p95 <= 2 seconds |

Search-result correctness, price breakdown, filter/sort behavior, and cache isolation must be verified during load; a fast wrong response does not pass.

### Booking traffic

| Operation | Workload | Target |
|---|---|---|
| Create booking | 5 requests/second for 10 minutes with controlled provider latency | p95 <= 8 seconds for known outcomes; < 1% platform-caused failures |
| Duplicate booking burst | 20 concurrent submissions of the same intention | exactly one supplier creation and one payment authorization |
| Cancellation | 2 requests/second for 10 minutes | p95 <= 6 seconds for known outcomes; zero duplicate cancellations/refunds |
| Reconciliation | 1,000 due records | no record loss or duplicate business effect; oldest eligible record age trends toward zero |

Provider-declined or deliberately injected failures are reported separately from platform-caused failures.

### Static data

- Import at least 100,000 establishments plus related reference records.
- Complete the documented test dataset within 10 minutes on the reference environment.
- Keep application heap within its configured limit without loading the complete source into memory.
- Reject/quarantine malformed records with counts and reasons.
- Publish the new catalogue atomically; readers see either the previous valid version or the new valid version, never a partial import.
- A failed import leaves the previous catalogue available.

### Background work

- 99% of normal notification/outbox events begin processing within 30 seconds.
- A worker restart does not lose an event.
- Duplicate delivery attempts do not create duplicate documents or customer messages where the provider supports stable identity/deduplication.
- Queue age, retries, terminal failures, and reconciliation-required records are visible and alertable.

## 4. Test layers

### Unit tests

Fast, isolated tests for:

- money, markup, rounding, promotion eligibility and priority;
- cache-key canonicalization;
- booking/payment state transitions;
- retry classification;
- input validation and masking utilities.

### Module/integration tests

Use real PostgreSQL and Redis containers where their behavior matters:

- migrations, constraints, transactions, indexes, locking, and concurrent idempotency;
- cache TTL, serialization, and isolation;
- outbox claiming and restart behavior;
- repository queries and pagination.

Mocks must not replace the database/cache in tests intended to prove database/cache semantics.

### Provider contract tests

Use controlled HTTP stubs to verify:

- request mapping, authentication headers, timeouts, and response mapping;
- success, rejection, slow response, timeout-before/after processing, malformed data, and rate limiting;
- no supplier DTO leakage into our public/domain contracts;
- Stripe/webhook signature, replay, amount, currency, and state-transition behavior.

No proprietary supplier examples are copied into a public repository; test fixtures use our own synthetic contract data.

### End-to-end tests

Exercise a small set of complete business journeys:

- search -> details -> quote -> payment authorization -> booking -> capture -> confirmation;
- price increase requiring acceptance;
- supplier rejection releasing authorization;
- unknown supplier outcome followed by reconciliation;
- cancellation quote -> cancellation -> refund -> notification;
- administrative rule change reflected in later pricing with audit history.

### Resilience and concurrency tests

- application/worker restart at external-effect boundaries;
- concurrent duplicate booking and cancellation requests;
- database/cache/provider outage and recovery;
- connection-pool exhaustion and bounded queues;
- outbox duplicate publication and consumer deduplication;
- promotion changes during quote/booking validation.

### Security tests

Follow the accepted security document: authorization/ownership, enumeration resistance, token expiry/replay, webhook validation, injection/content handling, redaction, rate limits, and dependency/secret scanning.

### Load tests

Use version-controlled k6 scenarios with seeded synthetic data. Separate smoke, baseline, stress, spike, and soak purposes:

- **Smoke:** tiny workload verifies the script/environment.
- **Baseline:** proves proposed targets under normal load.
- **Stress:** increases load to find saturation and graceful degradation.
- **Spike:** tests sudden bursts and recovery.
- **Soak:** runs long enough to reveal leaks, queue growth, or cache/connection problems.

We do not optimize before measuring. Each optimization records the bottleneck, change, before/after result, and trade-off.

## 5. Quality gates

- All critical business-rule and state-transition branches have direct tests.
- Critical domain modules target >= 90% branch coverage; the repository targets >= 80% line coverage as a warning signal, not proof of quality.
- No ignored/flaky test is accepted without a tracked reason and owner.
- Integration tests verify migrations from a clean database.
- Public API changes update OpenAPI and compatibility tests.
- High/critical dependency or container findings require resolution or documented, time-bounded risk acceptance.
- Performance thresholds run in the controlled performance pipeline, not necessarily on every developer commit.
- A release candidate includes a traceable result report and known limitations.

## 6. Recovery targets

The portfolio environment will demonstrate backup and restore, but final production recovery objectives depend on deployment and business cost.

Proposed demonstration targets:

- Restore the PostgreSQL dataset and restart the application within 30 minutes in a rehearsed exercise.
- Lose no more than the documented backup interval during that exercise.
- Rebuild Redis entirely from authoritative data; Redis is never the sole record of bookings, payments, or commercial rules.
- Resume outbox and reconciliation work without duplicate business effects.

We will publish measured recovery results rather than claiming high availability from application code alone.

## 7. Required evidence for the portfolio

- Test strategy mapped to requirement IDs
- Automated test report
- Coverage report with interpretation
- k6 scripts and summarized baseline/stress/soak results
- Metrics/dashboard screenshots or exported views
- One investigated bottleneck with before/after evidence
- Backup/restore exercise record
- Known limitations and production-readiness checklist

## 8. Phase 0 closure decision

Accepting these targets closes Phase 0 if all previous review documents remain accepted. Phase 1 will then design the modular architecture, module contracts, dependency rules, runtime components, deployment context, and architecture decision records needed to satisfy these requirements.
