# Phase 0 Review

Status: Complete - accepted on 2026-08-06

## 1. Review outcome so far

The product idea is viable as a portfolio project, and the supplied material is enough to define a realistic first release. It is not enough to make an unconditional production commitment because commercial rules, failure policies, security expectations, and performance targets were not specified.

The correct response is not to stop. We use documented, reversible defaults for the portfolio version and keep real-provider behavior behind an adapter.

## 2. Recommended MVP boundary

### Included

- Destination autocomplete from synchronized catalogue data
- Hotel availability search through a mock supplier adapter
- Property and room/rate details
- Total-stay pricing for one or more rooms
- Markup, coupon, weekly-deal, and last-minute-deal rules
- Search caching, filtering, sorting, and pagination
- Guest booking with duplicate-request protection
- Cancellation-charge quote and full-booking cancellation
- Stripe test-mode authorization, capture, release, and refund
- Confirmation, cancellation, receipt, and refund notifications using local/test delivery
- Booking status history, audit data, structured logs, metrics, and health checks
- Database migrations, automated tests, API documentation, containers, and measured load tests
- Minimal protected operations APIs to inspect failed bookings and synchronization jobs

### Deferred until the core flow works

- Full administrator user interface
- Monthly financial reporting UI
- Customer accounts and saved travellers
- Multiple hotel suppliers
- Real payments and production supplier certification
- Multiple currencies and languages
- Partial room cancellation and partial refunds
- Cloud-scale infrastructure and microservices

This is a scope reduction, not a quality reduction. The included flow must still handle failures safely and be tested properly.

## 3. Proposed business defaults

| Area | Proposed portfolio decision | Reason |
|---|---|---|
| Customer identity | Guest checkout; no customer account in MVP | Keeps focus on travel-domain workflows |
| Market | United Kingdom, English (`en-GB`), GBP | Matches the source scenario and constrains scope |
| Search price | Total stay for all requested rooms, with a full breakdown | Customers need a comparable payable amount |
| Local hotel charges | Display separately and never imply they are prepaid | Supplier documentation identifies locally payable charges |
| Money | Decimal values plus ISO currency; round only at defined calculation boundaries | Prevents floating-point and inconsistent rounding errors |
| Availability cache | Exact canonical search key; configurable 5-minute TTL | Availability is volatile; daily reuse is unsafe |
| Details cache | Configurable 2-minute TTL, then revalidate before booking | Limits stale rate/term exposure |
| Weekly deals | Ten eligible properties per destination and ISO week, selected deterministically | Stable customer experience and reproducible tests |
| Last-minute window | Check-in within the next 7 calendar days | Clear, testable default where the source is silent |
| Promotion stacking | One promotion only; coupon cannot combine with weekly/last-minute deal | Matches the supplied restriction and simplifies explanation |
| Promotion priority | Valid coupon, otherwise last-minute deal, otherwise weekly deal | Explicit and deterministic |
| Price order | Supplier total -> markup -> one discount -> booking fee | Keeps commercial components explainable; taxes/local charges remain explicit |
| Price change | Require new confirmation for any increase; accept decreases automatically | Never charge more than the traveller approved |
| Cancellation | Full-booking cancellation only in MVP | Avoids complex multi-room partial state initially |
| Architecture | Modular monolith | Strong boundaries without distributed-system overhead |
| Supplier | Deterministic mock behind a provider port/adapter | Enables real testing without credentials or publishing proprietary contracts |

## 4. Proposed booking and payment policy

Happy path:

1. Validate the booking request and idempotency key.
2. Revalidate current room details, price, and cancellation terms.
3. Create a local booking attempt and immutable price snapshot.
4. Authorize the payment in test mode.
5. Ask the supplier to create the booking.
6. If supplier confirmation succeeds, capture the authorization.
7. Mark the booking confirmed and queue confirmation/receipt notifications.

Failure policy:

- Payment authorization fails: do not call the supplier; mark the attempt failed.
- Supplier explicitly rejects: release the authorization and mark the booking failed.
- Supplier call times out or returns an unknown outcome: do not retry creation blindly and do not capture yet; mark the booking `RECONCILIATION_REQUIRED` and query supplier state.
- Supplier confirms but capture fails: preserve the confirmed supplier booking, mark `PAYMENT_ACTION_REQUIRED`, and alert operations. Do not pretend the booking failed.
- Email fails: keep the booking confirmed and retry notification separately.

These rules are intentionally conservative. They expose real-world distributed transaction problems without pretending that a database transaction can include external providers.

## 5. Provisional state models

### Booking

`DRAFT -> VALIDATING -> PAYMENT_AUTHORIZED -> SUPPLIER_PENDING -> CONFIRMED`

Exceptional states:

- `REJECTED`
- `RECONCILIATION_REQUIRED`
- `PAYMENT_ACTION_REQUIRED`
- `CANCELLATION_PENDING`
- `CANCELLED`
- `CANCELLATION_FAILED`

### Payment

`CREATED -> AUTHORIZATION_PENDING -> AUTHORIZED -> CAPTURE_PENDING -> CAPTURED`

Exceptional/compensating states:

- `AUTHORIZATION_FAILED`
- `RELEASE_PENDING`
- `RELEASED`
- `CAPTURE_FAILED`
- `REFUND_PENDING`
- `REFUNDED`
- `REFUND_FAILED`

The booking and payment states are separate because a confirmed hotel booking can temporarily coexist with a failed payment capture.

## 6. Acceptance examples

### Search example

Given a London search for two rooms with identical dates and occupants, when the same canonical request is repeated within five minutes, then the supplier is called once and the second response identifies that cached availability was used.

### Discount example

Given an eligible coupon and an eligible weekly deal, when the coupon is supplied, then only the coupon is applied and the response explains why the weekly deal was not used.

### Booking idempotency example

Given two create-booking requests with the same authenticated client and idempotency key, when both arrive concurrently, then at most one supplier booking and one payment authorization are created, and both callers receive the same resulting booking identity.

### Unknown supplier outcome example

Given an authorized payment and a supplier timeout during booking creation, when the result is unknown, then the platform does not submit a second booking, does not capture payment, records `RECONCILIATION_REQUIRED`, and exposes the case to operations.

## 7. Review gates

- [x] Product problem and actors identified
- [x] Customer journey identified
- [x] Proposed MVP separated from later releases
- [x] Major hidden dependencies made visible
- [x] Recommended business defaults documented
- [x] High-risk failure policy proposed
- [x] MVP boundary accepted
- [x] Business defaults accepted
- [x] Booking/payment policy accepted
- [x] Performance targets agreed
- [x] Security/privacy defaults agreed
- [x] Phase 0 formally closed

## 8. Items intentionally left for the next review step

- Exact performance and load-test targets
- Authentication and administrator roles
- Personal-data retention and deletion period
- Final API acceptance criteria for each MVP capability
- Whether a simple demonstration frontend belongs in the main delivery plan
