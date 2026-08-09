# Runtime and Container Architecture

Status: Accepted on 2026-08-06

## 1. Lesson: “container” does not mean only Docker

In the C4 architecture model, a container is a separately running or deployable application/data store, such as a web application, Spring Boot process, database, cache, or object store. Docker is one way to package and run these containers.

A **module** is an internal code boundary. A **runtime container** is a running/deployable boundary. Our Spring Boot application contains several business modules while remaining one application architecture.

## 2. Proposed runtime view

```mermaid
flowchart LR
    Traveller["Traveller browser"]
    Staff["Staff browser"]

    subgraph Platform["Travel Booking Platform"]
        Web["Web application\nCustomer and minimal staff UI"]
        App["Travel backend\nSpring Boot modular monolith\nREST API + background jobs"]
        PG[("PostgreSQL\nSystem of record")]
        Redis[("Redis\nDisposable cache and rate-limit state")]
        Objects[("S3-compatible object storage\nGenerated documents")]

        Web -->|"HTTPS JSON API"| App
        App -->|"Transactions, constraints, outbox"| PG
        App -->|"Availability/catalogue cache, bounded ephemeral state"| Redis
        App -->|"Versioned PDFs/documents"| Objects
    end

    Supplier["Hotel supplier API\nMock HTTP server locally"]
    Stripe["Stripe API + webhooks\nTest mode"]
    Email["Email provider\nMailpit locally / SES later"]
    IdP["OIDC identity provider\nDevelopment provider locally"]
    Maps["Map provider"]
    Analytics["Analytics provider"]
    Metrics["Metrics visualization\nPrometheus + Grafana locally"]

    Traveller -->|"HTTPS"| Web
    Staff -->|"HTTPS"| Web
    Web <-->|"Hosted payment fields/tokens"| Stripe
    Web -->|"Tiles/geographic presentation"| Maps
    Web -->|"Consent-approved events"| Analytics
    Web <-->|"Staff login"| IdP

    App <-->|"Static data, availability, booking, cancellation"| Supplier
    App <-->|"Payment commands and signed events"| Stripe
    App -->|"Email and attachments"| Email
    App <-->|"Validate staff identity/claims"| IdP
    Metrics -->|"Scrape metrics/health"| App
```

## 3. Container responsibilities

### Web application

- Renders traveller and minimal staff experiences.
- Collects search/booking inputs and calls the backend API.
- Uses provider-hosted payment fields so raw card data does not pass through our backend.
- Calls maps and consent-approved analytics without sharing booking/payment secrets.
- Contains presentation logic, not authoritative price or promotion calculations.

The frontend framework remains a later implementation decision; the backend contracts do not depend on it.

### Travel backend

- One Spring Boot deployable containing strongly separated business modules.
- Owns validation, pricing, promotions, booking/cancellation orchestration, local payment workflow, static synchronization, administration, security policy, audit, and public contracts.
- Handles synchronous HTTP requests and bounded background jobs.
- Exposes health and metrics; emits structured logs to standard output.
- Is horizontally replicable because persistent truth is not stored in process memory.

### PostgreSQL

- Authoritative store for commercial rules, quotes/snapshots as required, bookings, state history, payment attempts, audit, static catalogue versions, synchronization metadata, idempotency, reconciliation work, and transactional outbox.
- Enforces important uniqueness and consistency constraints.
- Uses repeatable schema migrations.
- Is not bypassed by Redis for correctness-critical writes.

### Redis

- Stores disposable availability/static-query caches and bounded rate-limit counters.
- May support short-lived non-authoritative coordination where loss has defined behavior.
- Never becomes the only record of a booking, payment, promotion, idempotency decision, or outbox event.
- Can be flushed and rebuilt without losing business truth.

### S3-compatible object storage

- Stores generated confirmation, cancellation, receipt, and refund documents using non-guessable object keys.
- Backend mediates authorized access; objects are not permanently public.
- Local environment may use MinIO; cloud provider remains a deployment decision.
- Database stores document metadata, checksum, template version, and object reference—not a local machine path.

### External/local development containers

- A controlled HTTP mock represents supplier behavior, including delay, rejection, malformed response, timeout, and ambiguous outcomes. It is test infrastructure, not a product microservice.
- Mailpit captures development email without sending real messages.
- A development OIDC provider supports realistic staff login without hard-coded production bypasses.
- Prometheus/Grafana collect and display the metrics required by the accepted performance plan.

## 4. Background processing without a message broker

Initial background work uses PostgreSQL-backed durable records:

- transactional outbox publication;
- email/document tasks;
- booking/cancellation reconciliation;
- static-data synchronization;
- scheduled cleanup/retention tasks.

Workers claim records with database locking, process them idempotently, and reschedule retryable failures with bounded backoff.

We will not introduce Kafka or RabbitMQ initially because:

- PostgreSQL is already required and can durably support the MVP workload;
- a broker adds another failure, security, deployment, and observability boundary;
- our accepted throughput does not demonstrate a broker bottleneck;
- the outbox/event contracts preserve a future migration path if measurements justify one.

This is a deliberate complexity budget, not a claim that brokers are unnecessary in all systems.

## 5. Process modes

The same backend artifact supports:

- **combined mode** for simple local development: API and background workers in one process;
- **API mode** for serving HTTP requests;
- **worker mode** for outbox, reconciliation, notification, and import work.

Portfolio Docker Compose begins in combined mode unless isolation is needed for a test. A production-style deployment may run API and worker replicas separately using the same codebase and module model. This separates resource usage without turning modules into microservices.

Scheduled/worker records use database coordination so multiple replicas do not perform the same job incorrectly.

## 6. Scaling behavior

- Add stateless backend API replicas behind deployment-provided load balancing.
- Scale worker replicas according to durable queue age and job duration.
- Redis absorbs repeated availability reads but correctness remains safe on cache miss/loss.
- Database indexes, query plans, pool limits, and locking are measured before scaling application instances blindly.
- Static imports stream/chunk data and publish a validated catalogue version atomically.
- Object storage is shared by all replicas; local container filesystems are disposable.

Microservices are not required for horizontal scaling of this architecture.

## 7. Failure behavior

| Container/dependency unavailable | Expected behavior |
|---|---|
| PostgreSQL | Readiness fails; correctness-dependent operations stop rather than inventing state |
| Redis | Cached operations miss/degrade within supplier capacity; booking/idempotency truth remains safe in PostgreSQL |
| Object storage | Booking truth can complete; document generation/delivery remains pending and retries |
| Worker process | API may continue; durable work accumulates, queue-age metrics alert, restart resumes |
| Supplier mock/real API | Catalogue may remain viewable; live search/booking returns safe dependency outcomes |
| Stripe | Search continues; booking stops before unsafe supplier creation or enters accepted recovery policy |
| Email | Booking continues; outbox work retries independently |
| Metrics visualization | Business traffic continues; monitoring outage must itself be detectable operationally |

## 8. Network/API rules

- All non-local traffic uses TLS.
- Public/staff API authorization is enforced by the backend, not only hidden UI buttons.
- Backend external calls have explicit connection/request timeouts, bounded payloads, safe redirects, and correlation.
- Stripe webhooks enter through a dedicated verified endpoint.
- Supplier/payment/email models are translated at adapters and do not become public API/domain/database contracts.
- Health endpoints distinguish liveness from readiness and do not expose secrets.
- Database, Redis, and object storage are not publicly reachable in a deployed environment.

## 9. Important non-decisions

This view does not yet choose:

- exact Java/Spring/library versions;
- frontend framework;
- cloud provider or orchestration platform;
- database schema/table names;
- internal package/module dependencies;
- exact REST resources;
- migration library;
- production OIDC or object-storage vendor.

Those choices will be made only at the appropriate architecture/implementation decision point.

## 10. Review decision

Accept this runtime view if one modular backend deployable, PostgreSQL as system of record, Redis as disposable cache, S3-compatible document storage, database-backed durable background work, and provider adapters match the desired MVP.
