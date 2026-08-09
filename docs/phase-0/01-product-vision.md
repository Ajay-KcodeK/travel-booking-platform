# Phase 0: Product Vision and Discovery

Status: Draft for review

## 1. Problem statement

A traveller needs to search available hotel inventory, understand the final price and applicable promotions, inspect room details, create a booking, and cancel it when permitted. Operations staff need enough reliable data to support those bookings.

The platform sits between a customer-facing application and an external hotel supplier. It must translate our stable business API into supplier-specific calls while protecting the rest of the system from supplier outages and contract changes.

## 2. Product vision

Build a trustworthy hotel booking backend that demonstrates:

- correct availability and pricing;
- explicit discount and markup rules;
- safe booking and cancellation workflows;
- resilient external integrations;
- synchronized hotel reference data;
- automated verification, documentation, and deployment;
- enough operational visibility to diagnose failures.

## 3. Actors

| Actor | Goal |
|---|---|
| Traveller | Search, compare, inspect, book, receive confirmation, and cancel |
| Administrator | Configure commercial rules and inspect bookings and revenue |
| Hotel supplier | Provide static content, live availability, details, booking, and cancellation operations |
| Payment provider | Authorize, capture, release, and refund money |
| Notification provider | Deliver booking and cancellation messages and documents |
| Support/operations | Investigate failed or inconsistent transactions safely |

## 4. Core customer journey

1. The traveller selects destination, stay dates, and room occupants.
2. The platform validates the request and obtains matching live availability.
3. The platform applies markup and eligible promotions, then returns sortable and pageable results.
4. The traveller opens a property and selects a room/rate.
5. The platform refreshes details and validates that price and cancellation terms are still acceptable.
6. The traveller supplies guest and payment information.
7. Payment and supplier booking operations are coordinated without creating duplicates.
8. The booking is stored with an auditable status history.
9. A confirmation and receipt are generated and sent.
10. If cancellation is requested, charges are shown before confirmation; the booking, payment, and notification states are updated safely.

## 5. Important discovery finding

The original five named modules do not describe the whole operational system. Booking depends on payment and notifications. Search depends on static data and supplier availability. Promotions affect price calculations. Admin functions control rules and expose financial data. These dependencies must be estimated explicitly.

## 6. Proposed product boundary

For the portfolio implementation, our system owns:

- public API contracts;
- search orchestration and caching;
- commercial price calculation;
- promotion eligibility;
- local booking records and status history;
- safe supplier orchestration;
- static catalogue synchronization;
- notification generation;
- operational and admin APIs;
- audit, metrics, tests, and containerized execution.

It does not own hotel inventory. Inventory and final supplier confirmation remain external responsibilities.

## 7. Success measures

- The demonstrated booking flow works end to end with a deterministic mock supplier.
- Repeated client requests cannot create duplicate bookings or payments.
- Every displayed price can be explained from net price, markup, promotion, fee, tax, and currency.
- External failures lead to known states and recoverable actions.
- Automated tests cover business rules and integration boundaries.
- Load-test targets and results are recorded, not merely claimed.
- A new developer can run the platform locally from documented steps.
