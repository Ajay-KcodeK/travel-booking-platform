# Requirements Catalogue

Status: Provisional. Items marked **TBD** require a product decision.

Requirement IDs give us a stable way to discuss, implement, test, and demonstrate behavior.

## 1. Search and property details

- **SRCH-01** Validate destination, check-in, check-out, adults, child ages, and room count before contacting a supplier.
- **SRCH-02** Obtain live property availability through a supplier adapter.
- **SRCH-03** Support multi-room searches and calculate a comparable lowest total stay price.
- **SRCH-04** Apply the active markup through one centralized pricing service.
- **SRCH-05** Cache searches only by a canonical representation of every price-affecting input.
- **SRCH-06** Return property results with pagination, sorting, and filters.
- **SRCH-07** Provide destination autocomplete from synchronized static data.
- **SRCH-08** Obtain current property/room details before booking.
- **SRCH-09** Expose the age and source of cached results.
- **SRCH-10** Define safe behavior when the supplier is slow, unavailable, or returns partial/malformed data. **TBD**

## 2. Pricing and discounts

- **PRICE-01** Preserve supplier net price separately from all customer-facing adjustments.
- **PRICE-02** Store a calculation breakdown for net price, markup, discount, booking fee, taxes, and final total.
- **PRICE-03** Apply percentage markup according to an explicit rounding policy. **TBD**
- **DISC-01** Support coupon eligibility by active days, minimum nights, and minimum spend.
- **DISC-02** Prevent coupon combination with weekly or last-minute deals.
- **DISC-03** Select and cache a configured set of weekly-deal properties per destination.
- **DISC-04** Select and prioritize last-minute-deal properties only for eligible dates.
- **DISC-05** Invalidate promotion caches when a promotion changes or is deactivated.
- **DISC-06** Make promotional selection reproducible and explainable; avoid uncontrolled randomness.
- **DISC-07** Record why a promotion was applied or rejected.
- **DISC-08** Define promotion priority and the price component to which each discount applies. **TBD**

## 3. Booking

- **BOOK-01** Follow the supplier's required availability -> details -> create-booking sequence.
- **BOOK-02** Generate a unique, non-guessable affiliate reference.
- **BOOK-03** Require an idempotency key for booking creation.
- **BOOK-04** Store the request, agreed price snapshot, supplier reference, affiliate reference, and state transitions.
- **BOOK-05** Model booking as explicit states rather than a single mutable success flag.
- **BOOK-06** Handle price or availability changes before confirmation through a defined customer decision. **TBD**
- **BOOK-07** Classify failures as retryable, non-retryable, or requiring manual reconciliation.
- **BOOK-08** Never retry a create-booking operation blindly when its outcome is unknown.
- **BOOK-09** Retrieve cancellation charges before confirming cancellation.
- **BOOK-10** Make cancellation idempotent and retain an audit history.
- **BOOK-11** Reconcile local state with supplier state after timeouts or ambiguous responses.

## 4. Payment - dependent scope

- **PAY-01** Use provider-hosted tokenization; raw card details must not enter our database or logs.
- **PAY-02** Support authorization, capture, authorization release, and refund in test mode.
- **PAY-03** Link each payment attempt and provider reference to a booking.
- **PAY-04** Require idempotency for charge and refund operations.
- **PAY-05** Define the ordering and compensation policy between payment and supplier booking. **TBD**
- **PAY-06** Record payment state independently from booking state.
- **PAY-07** Determine how UK-card-only and Strong Customer Authentication requirements will be enforced. **TBD**
- **PAY-08** Keep payment-provider webhooks authenticated, replay-safe, and auditable.

## 5. Static data

- **DATA-01** Import countries, provinces/regions, locations, establishments, room types, images, facilities, board types, and relevant errata/reference data.
- **DATA-02** Support a full initial import and incremental/difference updates where the provider permits them.
- **DATA-03** Run synchronization on a schedule and also allow an authorized manual run.
- **DATA-04** Stage and validate an import before making it visible.
- **DATA-05** Track source version, start/end time, counts, rejected records, and outcome.
- **DATA-06** Apply an explicit inclusion/exclusion policy for countries, cities, or properties.
- **DATA-07** Avoid deleting still-referenced booking history when supplier catalogue entries disappear.
- **DATA-08** Refresh/invalidate related caches only after a successful publication.

## 6. Notifications and documents - dependent scope

- **NOTIF-01** Queue confirmation, cancellation, receipt, and refund notifications.
- **NOTIF-02** Generate portfolio-safe PDF documents from versioned templates.
- **NOTIF-03** Retry transient delivery failures without duplicating messages.
- **NOTIF-04** Store delivery status without exposing sensitive content in logs.
- **NOTIF-05** Keep booking success independent from temporary email failure.

## 7. Administration - later release unless accepted into MVP

- **ADMIN-01** Protect all administrative operations with role-based authorization.
- **ADMIN-02** Search and filter bookings without exposing unnecessary personal data.
- **ADMIN-03** Configure markups, booking fees, coupons, weekly deals, and last-minute deals.
- **ADMIN-04** Preserve who changed a commercial rule, when, and from/to values.
- **ADMIN-05** Produce monthly revenue based on a documented accounting rule.
- **ADMIN-06** Retrieve generated booking documents under strict authorization.

## 8. Non-functional requirements

- **NFR-SEC-01** Secrets come from environment/secret storage and never enter source control.
- **NFR-SEC-02** Validate and limit all untrusted input; redact credentials, tokens, and personal data from logs.
- **NFR-SEC-03** Define authentication, authorization, retention, deletion, and privacy requirements before production use.
- **NFR-REL-01** Use timeouts, bounded retries with backoff/jitter, circuit breaking where justified, and reconciliation for ambiguous external outcomes.
- **NFR-REL-02** Persist critical state changes transactionally and publish asynchronous work reliably.
- **NFR-OBS-01** Provide structured logs, correlation IDs, metrics, health checks, and actionable failure information.
- **NFR-PERF-01** Agree measurable latency, throughput, concurrency, cache-hit, and error-rate targets before load testing.
- **NFR-TEST-01** Include unit, integration, contract, end-to-end, and load tests appropriate to each risk.
- **NFR-DOC-01** Publish OpenAPI documentation and local setup instructions.
- **NFR-DEPLOY-01** Run locally through containers with repeatable database migrations and health checks.
- **NFR-MAINT-01** Keep supplier-specific models behind an adapter; do not leak them through public APIs or domain logic.

## 9. Definition of done for any requirement

A requirement is done only when:

1. its behavior and edge cases are agreed;
2. implementation is complete;
3. automated tests cover the important success and failure paths;
4. API/schema documentation is updated;
5. logs and metrics are sufficient to operate it;
6. security and privacy implications are reviewed;
7. it runs in the documented containerized environment;
8. no unresolved critical defect remains.
