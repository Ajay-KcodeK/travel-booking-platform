# Booking Reliability Review

Status: Accepted on 2026-08-06

## 1. Why booking is a workflow, not one database insert

A booking coordinates our database, a payment provider, and a hotel supplier. These systems cannot participate in one ordinary database transaction. A partial failure can leave each system with a different truth.

The design must make every intermediate state visible and recoverable.

## 2. Three identities with different purposes

Every booking operation uses:

| Identity | Purpose |
|---|---|
| `bookingId` | Our permanent internal/public booking identity |
| `affiliateRef` | Unique reference sent to and searchable at the hotel supplier |
| `idempotencyKey` | Client-generated identity of one create-booking intention |

The idempotency key is scoped to the calling client. A unique database constraint on `(clientId, idempotencyKey)` prevents two concurrent requests from creating two booking workflows.

Reusing a key with an identical request returns the original operation/result. Reusing it with a materially different request returns an `IDEMPOTENCY_KEY_CONFLICT` error.

## 3. Data captured before external effects

Before authorizing payment or creating a supplier booking, persist:

- booking and affiliate identities;
- idempotency key and canonical request hash;
- traveller-approved quote and price snapshot;
- guest/contact details required for fulfilment;
- selected supplier rate/room identifiers and cancellation terms;
- initial booking state and timestamp;
- correlation ID for logs and tracing.

Sensitive data must be minimized and redacted from logs. Raw card data is never accepted or stored.

## 4. Proposed happy path

1. Validate the request, quote, and idempotency key.
2. Atomically create or load the booking attempt.
3. Revalidate supplier availability, price, and cancellation terms.
4. Authorize the traveller-approved amount through the payment provider.
5. Send one create-booking request with the stable `affiliateRef`.
6. Persist supplier confirmation and reference.
7. Capture the authorized payment.
8. Mark the booking confirmed.
9. Reliably enqueue confirmation and receipt notifications.
10. Return the booking result.

Notification delivery is not part of booking success. A temporary email outage must not undo a confirmed hotel booking.

## 5. Booking states and permitted intent

| State | Meaning | Safe automated action |
|---|---|---|
| `CREATED` | Local attempt exists; no external effect confirmed | Continue validation |
| `VALIDATING` | Quote and supplier terms are being refreshed | Complete or fail validation |
| `PAYMENT_AUTHORIZED` | Funds are reserved, not captured | Attempt supplier booking |
| `SUPPLIER_PENDING` | Supplier request sent; final outcome not yet persisted | Await response; reconcile after timeout |
| `CONFIRMED` | Supplier booking confirmed and payment captured | Queue/retry notifications |
| `REJECTED` | Booking definitively not created | Release authorization if necessary |
| `RECONCILIATION_REQUIRED` | Supplier outcome is unknown | Search/query supplier using references |
| `PAYMENT_ACTION_REQUIRED` | Supplier confirmed but capture did not complete | Retry/query capture under controlled policy; alert operations |
| `CANCELLATION_PENDING` | Cancellation request accepted and in progress | Query/reconcile supplier as needed |
| `CANCELLED` | Supplier cancellation confirmed; refund/release tracked separately | Queue cancellation notification |
| `CANCELLATION_FAILED` | Cancellation definitively rejected or needs intervention | Preserve booking; expose reason |

State transitions are validated. Code cannot jump arbitrarily from one value to another.

## 6. Retry classification

### Safe to retry automatically

- Read-only availability/details calls after a transient connection failure
- Email delivery using a stable message identity
- A payment call using the provider's idempotency key, after first querying known status where appropriate
- Supplier status/search queries

All automated retries are bounded, use exponential backoff with jitter, and stop on non-transient errors.

### Never retry blindly

- Supplier create-booking after a timeout
- Supplier cancellation after an unknown response
- Payment capture/refund without a stable provider idempotency identity

For these operations, timeout means **unknown**, not **failed**.

### Do not retry

- Invalid request or expired quote
- Invalid coupon
- Card declined
- Supplier's explicit no-availability or validation rejection
- Authentication/authorization failure

## 7. Failure matrix

| Failure point | Known truth | Booking action | Payment action |
|---|---|---|---|
| Quote validation fails | No supplier booking attempted | `REJECTED` | None |
| Authorization declined | No supplier booking attempted | `REJECTED` | Record failed attempt |
| Supplier explicitly rejects | Booking not created | `REJECTED` | Release authorization |
| Supplier times out during creation | Outcome unknown | `RECONCILIATION_REQUIRED` | Keep authorization temporarily; do not capture |
| Supplier confirms, capture succeeds | Booking and money confirmed | `CONFIRMED` | `CAPTURED` |
| Supplier confirms, capture fails | Booking exists but money unresolved | `PAYMENT_ACTION_REQUIRED` | Controlled retry/query plus alert |
| Response to customer is lost after confirmation | Booking remains confirmed | Return same result on repeated idempotent request | Do not create/capture again |
| Email fails | Booking remains confirmed | Retry notification separately | No change |

Authorization expiry and the maximum reconciliation window will be configurable and testable.

## 8. Reconciliation

Reconciliation resolves ambiguous outcomes:

1. A worker claims a due reconciliation record using locking that prevents duplicate workers.
2. It queries the supplier using `affiliateRef` and any known supplier reference.
3. If found confirmed, it stores confirmation and proceeds to controlled payment capture.
4. If definitively absent after the agreed window, it releases the payment authorization and rejects the booking.
5. If still unknown, it reschedules with bounded backoff and eventually alerts operations.
6. Every attempt and decision is auditable.

The worker itself is restart-safe. Crashing halfway through cannot lose the work or duplicate the business effect.

## 9. Reliable notification hand-off

Updating the booking and publishing an email directly are two separate operations. A crash between them can lose the email.

Use a transactional outbox:

1. In the same database transaction that confirms/cancels the booking, insert an outbox event.
2. A background publisher reads unpublished events.
3. It sends each event with a stable message identity.
4. The notification handler deduplicates and records delivery attempts.

This provides at-least-once delivery with idempotent handling. It does not claim magical exactly-once delivery across networks.

## 10. Cancellation policy for MVP

1. Fetch and display current cancellation charges before consent.
2. Issue a short-lived cancellation quote.
3. Require an idempotency key when the traveller confirms cancellation.
4. Submit full-booking cancellation to the supplier.
5. If confirmed, store charges and cancellation reference, then refund/release the correct amount.
6. If the cancellation outcome is unknown, reconcile before retrying.
7. Track refund state independently; email failure does not change cancellation truth.

Partial room cancellation is deferred.

## 11. Required tests

- Same idempotency key with same and different payloads
- Two concurrent requests with one idempotency key
- Lost HTTP response followed by client retry
- Supplier rejection, timeout-before-send, timeout-after-send, malformed response, and slow response
- Payment decline, authorization timeout, capture failure, and duplicate webhook
- Reconciliation finds confirmed, absent, and repeatedly unknown outcomes
- Application crash/restart at each external-operation boundary
- Invalid state transitions
- Outbox duplicate publication and notification deduplication
- Cancellation quote expiry, duplicate cancellation, unknown result, and refund failure

## 12. Review decision

Accepting this policy locks the MVP reliability semantics. Exact timeout durations, attempt counts, and provider-specific query capabilities remain configuration/integration decisions for later implementation.
