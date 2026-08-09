# Module Boundaries and Dependency Rules

Status: Accepted on 2026-08-06

## 1. Lesson: a modular monolith is defined by rules

Putting classes into folders named `booking`, `payment`, and `search` does not create modules if every folder can access every table, entity, repository, or internal service.

A real module:

- owns a cohesive business responsibility;
- owns its model and persistence behavior;
- exposes a small application API and/or events;
- hides implementation details;
- depends only in allowed directions;
- can be tested as a boundary;
- cannot be bypassed by another module.

## 2. Proposed business modules

| Module | Owns | Does not own |
|---|---|---|
| `catalog` | Destinations, properties, facilities, images, room-type reference data, catalogue versions, static synchronization | Live availability, customer price, bookings |
| `inventory` | Live supplier availability/details orchestration, normalization, freshness and availability caching | Customer markup/promotions, booking state |
| `commercial` | Money calculations, markup, fee, coupons/deals, promotion selection, quote snapshots/expiry/versioning | Supplier calls, guest data, payment execution |
| `search` | Public autocomplete/search/details use cases, filtering/sorting/pagination composition | Catalogue import, commercial rule persistence, supplier DTOs |
| `booking` | Booking/cancellation workflow, guest fulfilment data, idempotency, state history, supplier references, reconciliation | Raw card data, Stripe SDK details, email delivery |
| `payment` | Payment attempts/states, authorization/capture/release/refund commands, webhook deduplication, payment-provider port | Booking state, price calculation, guest communication |
| `fulfillment` | Versioned document generation, notification requests/attempts, delivery deduplication | Deciding whether booking/payment succeeded |
| `operations` | Authorized operational/admin use cases and composed read views | Direct ownership of other modules' tables/entities |
| `identityaccess` | Guest manage tokens, verified staff identity mapping, roles/policies and access decisions | Business workflow state |
| `audit` | Append-oriented audit records/projections from important business/security events | Changing the audited business state |

`commercial` intentionally contains pricing and promotions initially because they form one customer-offer decision. It can have internal subpackages for pricing, promotions, and quotes. Splitting them into separate top-level modules now would add contracts without independent ownership or deployment need.

## 3. Allowed dependency direction

```mermaid
flowchart TB
    Search["search\nCustomer discovery orchestration"]
    Booking["booking\nBooking and cancellation workflow"]
    Operations["operations\nStaff use cases and read composition"]

    Catalog["catalog\nStatic hotel content"]
    Inventory["inventory\nLive availability and details"]
    Commercial["commercial\nPricing, promotions and quotes"]
    Payment["payment\nProvider payment workflow"]
    Identity["identityaccess\nTokens, roles and policies"]

    Fulfillment["fulfillment\nDocuments and notifications"]
    Audit["audit\nAudit projections"]
    Kernel["shared kernel\nSmall stable value types"]

    Search --> Catalog
    Search --> Inventory
    Search --> Commercial

    Booking --> Inventory
    Booking --> Commercial
    Booking --> Payment
    Booking --> Identity

    Operations --> Catalog
    Operations --> Commercial
    Operations --> Booking
    Operations --> Payment
    Operations --> Identity

    Fulfillment -. "reacts to accepted events" .-> Booking
    Fulfillment -. "reacts to accepted events" .-> Payment
    Audit -. "projects accepted events" .-> Search
    Audit -. "projects accepted events" .-> Booking
    Audit -. "projects accepted events" .-> Payment
    Audit -. "projects accepted events" .-> Commercial

    Catalog --> Kernel
    Inventory --> Kernel
    Commercial --> Kernel
    Booking --> Kernel
    Payment --> Kernel
    Fulfillment --> Kernel
```

An arrow means the source may use the target's **published module API**, never its internals.

Dashed event arrows mean the consumer understands an event contract published by the producer. The producer does not depend on the consumer. For example, booking confirmation does not call an email service inside its transaction; fulfillment reacts afterward.

## 4. Why these directions matter

### Search orchestrates; catalogue does not know search

`search` combines catalogue content, live inventory, and commercial offers. `catalog`, `inventory`, and `commercial` remain reusable and unaware of the web search experience.

### Booking does not depend on search

Booking needs current inventory/details and a valid commercial quote, not pagination or search-result DTOs. Depending on `search` would couple a critical workflow to presentation-oriented discovery logic.

### Payment does not know booking

`booking` asks the `payment` module to authorize/capture/refund using a business payment command. Payment records its own state and publishes outcomes. It never updates booking tables or calls booking internals.

This allows the real case where payment and booking states temporarily disagree and require orchestration/reconciliation.

### Fulfillment is downstream

Email/PDF failures cannot decide booking truth. `fulfillment` consumes durable booking/payment events and retries independently.

### Operations composes; it does not steal ownership

Staff views may combine booking, payment, and audit information. `operations` uses published query APIs or dedicated read projections. It cannot import another module's repositories and mutate rows directly.

## 5. Supplier and technology adapters

Business modules define the ports they need:

- `catalog` defines a static catalogue source port;
- `inventory` defines availability/details provider ports;
- `booking` defines supplier booking/cancellation/query ports;
- `payment` defines a payment gateway port;
- `fulfillment` defines document storage and delivery ports;
- `identityaccess` defines identity/token provider ports as needed.

Outer adapters implement those ports:

```text
adapters
├── supplier
│   ├── mockhttp
│   └── supplierhttp
├── payment
│   └── stripe
├── notification
│   ├── mailpit
│   └── ses
├── storage
│   └── s3
└── identity
    └── oidc
```

Dependency direction is **adapter -> business port**. The domain does not import payment-provider, hotel-supplier, email-provider, Redis, JPA, HTTP, or object-storage classes.

Framework code still exists, but it stays near the boundary where it is needed.

## 6. Public module API

A module may expose:

- commands/use-case interfaces;
- query interfaces with purpose-specific results;
- stable identifiers/value objects;
- command/query result types;
- documented integration events;
- explicitly supported error/result contracts.

It does not expose:

- JPA entities or repositories;
- database row models;
- controllers;
- internal domain aggregates;
- provider SDK/request/response classes;
- cache clients or keys;
- generic mutable maps;
- “service” classes merely because another module wants to bypass a use case.

## 7. Proposed package shape

```text
com.ajay.travel
├── catalog
│   ├── api
│   ├── application
│   ├── domain
│   └── infrastructure
├── inventory
├── commercial
├── search
├── booking
├── payment
├── fulfillment
├── operations
├── identityaccess
├── audit
├── sharedkernel
└── bootstrap
```

Each substantial module may use the same internal layers when useful; empty ceremonial layers are not required. `bootstrap` wires the application and owns no business rules.

The shared kernel is deliberately tiny. Initial candidates are stable `Money`, `CurrencyCode`, common typed identifiers where truly shared, and time abstractions. It must not become a dumping ground for utilities, entities, repositories, or business services.

## 8. Communication rules

Use a synchronous module API when the caller needs an immediate answer to continue, such as:

- search obtains live inventory and a calculated offer;
- booking validates a quote;
- booking requests payment authorization;
- an operation queries booking/payment state.

Use an event when work is a downstream consequence and the initiating transaction should not wait, such as:

- booking confirmed/cancelled;
- payment captured/refunded;
- promotion configuration changed;
- static catalogue version published;
- notification/document requested;
- audit projection update.

An in-process event is not automatically durable. Events that must survive a crash use the accepted transactional-outbox mechanism.

## 9. Enforced forbidden dependencies

- No module imports another module's `domain`, `application`, or `infrastructure` package; only its `api` package.
- No cross-module JPA relationships or repository access.
- No direct writes to another module's tables.
- No controller-to-controller or internal HTTP calls inside the monolith.
- No dependency cycles.
- No business logic in controllers, provider adapters, persistence mappings, or scheduled-job entry points.
- No raw provider DTO crosses a module/public boundary.
- No Redis value is treated as authoritative business state.
- No synchronous booking transaction waits for email delivery.

These rules will be enforced with module verification tests using Spring Modulith and/or ArchUnit, plus code review.

## 10. Example: booking does not email directly

Incorrect coupling:

```text
booking -> EmailService -> SES SDK
```

If email fails, the booking transaction becomes ambiguous or rolls back locally even though the supplier booking may already exist.

Proposed flow:

```text
booking transaction -> booking state + outbox BookingConfirmed
outbox worker -> fulfillment module -> document + email adapter
```

The event contains identifiers and the minimum immutable facts needed. Sensitive data is obtained through authorized internal queries rather than copied broadly into every event.

## 11. Boundary verification examples

- `payment` code cannot import a `BookingEntity`.
- `search` cannot query the commercial-rule repository.
- `operations` cannot call `bookingRepository.save(...)`.
- `catalog` cannot depend on `search`.
- Stripe SDK types appear only in the Stripe adapter boundary.
- Supplier DTOs appear only in supplier adapter/mapping code.
- Module-level integration tests boot and verify their published use cases with controlled dependencies.

## 12. Review decision

Accept this module view if the responsibilities, dependency direction, port/adapter boundary, event policy, and enforced forbidden dependencies express the product correctly. Database table/schema ownership and precise event/data consistency will be designed next.
