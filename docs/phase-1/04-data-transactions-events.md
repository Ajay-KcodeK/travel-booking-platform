# Data Ownership, Transactions, and Events

Status: Accepted on 2026-08-06

## 1. Lesson: one database does not mean shared ownership

The modular monolith uses one PostgreSQL database initially, but each business module owns its data. Sharing a database server is an operational choice; sharing tables, entities, and repositories would be an architectural coupling choice.

Rules:

- only the owning module reads/writes its tables directly;
- another module uses the owner's published command/query API or event;
- database migrations are grouped and owned by module;
- JPA entities and repositories never cross a module boundary;
- a foreign module identity is stored as a typed value, not mapped as a cross-module entity relationship;
- cross-module foreign keys are not used by default and require an explicit architecture decision.

## 2. Proposed PostgreSQL ownership

| Schema/owner | Representative data |
|---|---|
| `catalog` | Country/province/location/property, facilities, images, room-type reference data, catalogue version, sync run/rejection metadata |
| `inventory` | Minimal durable supplier-observation/diagnostic metadata if required; live results primarily use Redis and are not booking truth |
| `commercial` | Markup/fee policies, coupons/deals, rule versions, deterministic deal selections, quotes and calculation breakdowns |
| `booking` | Booking, guest/contact fulfilment data, room/rate/term snapshots, state history, idempotency request, supplier attempts, cancellation, reconciliation work |
| `payment` | Payment, payment attempt, provider reference, state history, webhook receipt/deduplication |
| `fulfillment` | Document metadata/checksum/template version/object key, notification request and delivery attempts |
| `identityaccess` | Hashed manage-token metadata, revocation/use, staff-role/policy mapping where not exclusively provided by OIDC |
| `audit` | Append-oriented audit entries/projections |
| `operations` | Purpose-built eventually consistent staff read projections when composition is insufficient |
| `platform` | Transactional outbox/inbox mechanics and narrowly scoped technical coordination metadata |

Names are conceptual at this stage, not final table designs.

## 3. Snapshot rule

A booking must remain explainable even after catalogue content, markup, promotion, cancellation terms, or supplier data changes.

Therefore, `booking` stores immutable snapshots of the facts accepted for fulfilment:

- property/room display identifiers and essential labels;
- check-in/out and occupants;
- supplier rate/token/reference needed for fulfilment;
- traveller-approved price components, currency, and rule versions;
- cancellation terms accepted at booking time;
- guest/contact data required for the booking.

The snapshot is not a cross-module copy kept continuously synchronized. It is a historical fact about that booking. Current hotel descriptions and current commercial rules remain owned by their original modules.

## 4. Redis ownership

Redis keys are namespaced and owned:

- `inventory:*` - canonical availability/detail cache;
- `catalog:*` - autocomplete/query cache where useful;
- `commercial:*` - disposable promotion/deal-selection cache;
- `identityaccess:*` - bounded rate-limit or short-lived security state where loss behavior is safe;
- `platform:*` - narrowly approved technical counters/locks.

Rules:

- the owner defines key format, TTL, value schema, invalidation, and metrics;
- other modules cannot read another owner's keys directly;
- cache values are versioned when serialization compatibility matters;
- Redis loss is handled as cache/state loss, never booking/payment loss;
- idempotency truth for create booking/cancellation remains protected by PostgreSQL constraints.

## 5. Transaction boundary rule

Database transactions are short and local to one module's state change. Do not keep a transaction open while waiting for supplier, Stripe, email, or object storage.

Why:

- external calls may take seconds or time out;
- open transactions retain connections and locks;
- remote systems cannot roll back with PostgreSQL;
- rolling back our database does not undo a supplier booking or card operation.

The workflow persists intent before an external effect and persists the known outcome afterward.

## 6. Booking transaction sequence

```mermaid
sequenceDiagram
    participant Client
    participant Booking
    participant DB as PostgreSQL
    participant Commercial
    participant Inventory
    participant Payment
    participant Supplier
    participant Outbox

    Client->>Booking: Create booking + idempotency key
    Booking->>DB: TX1 create/load attempt and snapshot intent
    DB-->>Booking: Commit

    Booking->>Commercial: Validate quote
    Booking->>Inventory: Refresh details/terms
    Inventory-->>Booking: Current rate/availability
    Booking->>DB: TX2 persist validated state
    DB-->>Booking: Commit

    Booking->>Payment: Authorize approved amount
    Payment-->>Booking: Authorized / rejected / unknown
    Booking->>DB: TX3 persist payment-related booking state
    DB-->>Booking: Commit

    Booking->>DB: TX4 mark supplier pending
    DB-->>Booking: Commit
    Booking->>Supplier: Create using stable affiliateRef
    Supplier-->>Booking: Confirmed / rejected / timeout

    Booking->>DB: TX5 persist known outcome + outbox fact
    Booking->>Outbox: Same TX when confirmed/rejected
    DB-->>Booking: Commit

    Booking->>Payment: Capture only after supplier confirmation
    Payment-->>Booking: Captured / action required
    Booking->>DB: TX6 persist final known booking state + outbox
    DB-->>Booking: Commit
    Booking-->>Client: Stable result or pending-reconciliation result
```

The diagram shows logical local transactions, not proposed method names. Exact consolidation is allowed if it preserves the rule: no long transaction surrounds remote I/O, and every external effect has a durable before/after state.

## 7. Commands, queries, and events

### Command

A request for one owning module to change business state.

Examples:

- `CreateBooking`
- `AuthorizePayment`
- `ActivatePromotion`
- `RequestCancellation`

A command may be accepted, rejected, or return a pending outcome. It is not a statement that something already happened.

### Query

A request for information without intentional business-state change.

Examples:

- `FindDestinations`
- `GetCurrentDetails`
- `GetQuote`
- `GetBookingTimeline`

Operational metrics/cache effects do not turn a business query into a command.

### Event

An immutable past-tense fact owned by the producer.

Examples:

- `CatalogVersionPublished`
- `CommercialRuleChanged`
- `BookingConfirmed`
- `BookingCancellationConfirmed`
- `PaymentCaptured`
- `PaymentRefunded`
- `ReconciliationRequired`

Events are not vague instructions such as `SendEmail`; fulfillment may translate a business fact into its own notification command.

## 8. Synchronous versus asynchronous rule

Use synchronous module calls when an immediate result is required to answer or safely continue the current request:

- search obtains live inventory and a commercial offer;
- booking validates the quote and current terms;
- booking requests payment authorization;
- staff asks for current booking/payment state.

Use durable asynchronous events/work when the action is a downstream consequence, may be retried independently, or should not hold up the initiating request:

- notification/document generation;
- audit/read-projection updates;
- cache invalidation after rule/catalogue publication;
- reconciliation scheduling;
- retention/cleanup workflows.

Do not use events merely to avoid a normal function call. Asynchrony introduces delay, duplicate delivery, ordering, monitoring, and recovery work.

## 9. Transactional outbox and inbox

When a module changes state and publishes a required event, it writes both the state change and an outbox record in the same PostgreSQL transaction.

Outbox event envelope includes:

- globally unique `eventId`;
- event type and version;
- producer module;
- aggregate type/ID and aggregate sequence/version where ordering matters;
- occurred-at timestamp;
- correlation and causation IDs;
- minimal JSON payload and data-classification metadata;
- publication attempt/status metadata stored separately or safely updated.

Consumers process with at-least-once delivery semantics. An inbox/deduplication record with unique `(consumer, eventId)` prevents the same consumer from applying one event twice.

We do not claim exactly-once network delivery. We create exactly-once **business effects** where required through idempotent consumers, unique constraints, stable provider identities, and state checks.

## 10. Ordering and event evolution

- Do not assume global event ordering.
- Where sequence matters, include aggregate identity/version and reject/defer stale or missing transitions.
- Event consumers tolerate redelivery.
- Event types are versioned; additive compatible changes are preferred.
- Never silently change the meaning of an existing field/version.
- Large documents, raw provider payloads, secrets, and unnecessary PII do not belong in events.
- Consumers obtain additional authorized data from the owning module when necessary, while handling that data may have changed or been deleted.

## 11. Concurrency controls

- Unique `(clientId/guestSessionId, idempotencyKey)` constraint protects booking intention.
- Canonical request hash detects key reuse with a different payload.
- Optimistic versioning protects ordinary aggregate state transitions.
- Narrow row locks protect transitions where optimistic conflict handling is insufficient.
- Workers use claim/lease or `FOR UPDATE SKIP LOCKED`-style semantics so multiple replicas can cooperate.
- External provider calls are never made while holding a database row lock.
- A lease has expiry/recovery behavior; a crashed worker cannot own work forever.
- Provider idempotency keys and stable `affiliateRef` protect external effects in addition to local constraints.

## 12. Cross-module read strategy

Start with published query APIs and small compositions. Introduce a read projection only when a real staff/search query would otherwise require excessive coupling or poor performance.

Read projections:

- are owned by the consuming/reporting module;
- update from versioned events;
- are eventually consistent and expose/accept that freshness;
- can be rebuilt from authoritative sources/events where designed;
- never become a backdoor for writing source modules.

Example: an operations booking screen may project booking reference, booking state, payment state, notification state, and last failure. The projection improves reading but does not authorize Operations to change payment or booking tables directly.

## 13. Migration ownership

- Each module owns a changelog/migration directory for its schema.
- A module cannot alter another module's tables.
- Application startup/one controlled migration process applies changes in deterministic order.
- Destructive/incompatible migrations use expand-migrate-contract steps.
- Schema changes remain backward compatible during rolling deployment where required.
- Migrations are tested from an empty database and from supported prior versions.

The migration tool will be selected and recorded later; ownership rules do not depend on Flyway versus Liquibase.

## 14. Consistency expectations

| Concern | Consistency choice |
|---|---|
| Booking state/history within booking module | Strong local transaction |
| Payment state/history within payment module | Strong local transaction |
| Booking and provider payment together | Coordinated workflow; reconciled, not one atomic transaction |
| Booking confirmation and outbox fact | Same local transaction |
| Email/document after confirmation | Eventually consistent, durable and retryable |
| Audit/read projections | Eventually consistent with observable lag |
| Search availability | Time-bounded cached/live supplier observation |
| Booking price/terms | Revalidated synchronously before external effects |
| Catalogue version publication | Validated staging followed by atomic visible-version switch |

## 15. Review decision

Accept this design if schema ownership, immutable booking snapshots, short local transactions, command/query/event meanings, outbox/inbox delivery, concurrency controls, and eventual-consistency boundaries are appropriate for the MVP. Next we will record formal architecture decisions and choose the first vertical slice.
