# Architecture Decisions and First Vertical Slice

Status: Accepted on 2026-08-09

## 1. Lesson: an ADR records “why”

An architecture diagram shows structure. An ADR preserves the reason, consequences, and conditions that would justify changing a significant choice.

Phase 1 has produced accepted ADRs for:

1. Modular monolith
2. One PostgreSQL database with module-owned schemas
3. External-provider ports and adapters
4. PostgreSQL-backed durable background work without an initial broker
5. Redis as non-authoritative cache infrastructure
6. Short transactions that exclude remote I/O
7. S3-compatible generated-document storage

These records are immutable history after acceptance. A future decision supersedes an ADR instead of silently rewriting why the old architecture existed.

## 2. What a vertical slice means

A horizontal setup task might create all controllers, all entities, or all infrastructure without producing a usable outcome.

A vertical slice completes one small behavior across every necessary boundary:

```mermaid
flowchart LR
    Mock["Synthetic supplier catalogue"]
    Adapter["Supplier catalogue adapter"]
    Sync["catalog sync use case"]
    DB[("PostgreSQL staged + active catalogue version")]
    Event["CatalogVersionPublished outbox fact"]
    Search["search autocomplete use case"]
    API["GET destination autocomplete"]
    User["Traveller"]

    Mock --> Adapter --> Sync --> DB
    Sync --> Event
    DB --> Search --> API --> User
```

## 3. First slice: publish and autocomplete a synthetic destination catalogue

User outcome:

> After a valid synthetic supplier catalogue is synchronized, a traveller can type `lon` and receive `London, United Kingdom` from the active published catalogue.

This slice is intentionally small but proves architecture rather than only project setup.

### Included behavior

- Boot a minimal Spring application and PostgreSQL through the local container environment.
- Run repeatable database migrations for the `catalog` and technical outbox schemas.
- Call a synthetic mock supplier through the catalogue source port/HTTP adapter.
- Stream/read a tiny owned fixture containing valid and invalid destinations.
- Create a staged catalogue version, validate records/counts, and publish atomically only if valid.
- Preserve the previous active catalogue if synchronization fails.
- Write `CatalogVersionPublished` to the outbox in the publication transaction.
- Expose destination autocomplete through the `search` module's API.
- Normalize query text, enforce query/limit validation, and return stable public DTOs.
- Expose correlation, structured logs, health/readiness, and essential sync/query metrics.
- Document the endpoint through OpenAPI.
- Verify module boundaries automatically.

### Deliberately excluded from slice 1

- Redis autocomplete caching
- Live hotel availability
- Property/room data beyond what is needed for destination identity
- Pricing/promotions/quotes
- Booking/payment/notification modules
- Real supplier formats or credentials
- Staff UI and production OIDC
- Kubernetes/cloud deployment

Exclusion prevents a “small slice” from becoming the entire platform. Redis arrives with a measured cache use case; empty business modules are not scaffolded ceremonially.

## 4. Proposed public contract

Conceptual request:

```http
GET /api/v1/destinations/autocomplete?query=lon&limit=10
```

Conceptual success response:

```json
{
  "items": [
    {
      "id": "loc_london",
      "type": "CITY",
      "displayName": "London, United Kingdom",
      "countryCode": "GB"
    }
  ],
  "catalogVersion": "synthetic-v1"
}
```

The exact identifier representation will be finalized with the API/model design. Supplier IDs are not automatically exposed as our public identifiers.

## 5. Acceptance criteria

- `lon` returns London from the currently published valid version.
- Search is case/whitespace normalized according to documented rules.
- Blank/too-short/too-long query and invalid limit produce safe standardized validation errors.
- Results are deterministically ordered and capped by the allowed maximum.
- Failed/malformed synchronization does not replace the previous active version.
- Publication and `CatalogVersionPublished` outbox insertion commit atomically.
- Repeating the same supplier version is idempotent.
- No supplier DTO or database entity appears in the public response.
- `search` accesses catalogue only through the published `catalog.api` query contract.
- Module verification detects a deliberate forbidden dependency in a test fixture or rule test.
- Health/readiness distinguish application liveness from PostgreSQL readiness.
- Logs/metrics contain correlation and outcome information without source credentials/payload leakage.
- A new developer can start dependencies and exercise the endpoint using documented commands.

## 6. Test plan for slice 1

### Unit

- destination/query normalization;
- deterministic ordering;
- catalogue version state rules;
- malformed-record classification.

### Integration with real PostgreSQL container

- migrations from empty database;
- staged-to-active atomic publication;
- failed import preserves previous active version;
- duplicate version idempotency;
- outbox record committed with publication;
- concurrent publication has one valid winner.

### Supplier adapter contract

- valid response;
- malformed item;
- timeout;
- server rejection;
- bounded payload and mapping.

### API

- successful autocomplete;
- validation and standardized errors;
- stable JSON/OpenAPI contract;
- no internal/supplier fields leaked.

### Architecture

- package/module verification;
- only `catalog.api` is visible to `search`;
- adapter depends on the catalogue port, not the reverse.

### Performance smoke

- seed enough synthetic destinations to exercise indexes/query behavior;
- confirm basic autocomplete latency and query plan before adding Redis;
- record the environment/result without claiming the final accepted load target yet.

## 7. Implementation order

1. Verify current supported Java/Spring versions from official sources at implementation time.
2. Initialize build, formatting, test, and minimal application bootstrap.
3. Add PostgreSQL local environment and migration skeleton.
4. Create only the `catalog`, `search`, `sharedkernel`, `bootstrap`, and supplier-adapter boundaries needed by the slice.
5. Write executable architecture/module rules.
6. Implement catalogue version domain behavior and tests.
7. Implement persistence and atomic publication/outbox integration tests.
8. Implement synthetic supplier HTTP adapter and contract tests.
9. Implement autocomplete use case and public endpoint/contract tests.
10. Add health, metrics, structured logging/correlation, OpenAPI, and run documentation.
11. Run the complete test suite and a performance smoke test; record evidence and limitations.

## 8. Definition of done

The slice is done only when the endpoint works through the real local runtime, all acceptance tests pass, module rules pass, the failed-import scenario is demonstrated, the architecture documents match implementation, and setup is reproducible.

## 9. Review decision

Accept this slice if it is the right first implementation outcome. Acceptance does not close Phase 1 by itself; we will perform one final architecture consistency review and sign-off before code generation.
