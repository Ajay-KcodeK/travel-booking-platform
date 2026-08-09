# Scope, Assumptions, Risks, and Open Questions

Status: Draft. Unknowns must be resolved or deliberately accepted before production commitments.

## 1. Proposed releases

### Release A - Engineering foundation

- Modular Spring Boot service skeleton
- Database migrations
- Local container environment
- Mock supplier contract
- Health, logs, metrics, testing conventions, and API documentation

### Release B - Searchable catalogue MVP

- Static data synchronization
- Autocomplete and catalogue queries
- Live availability and details through the mock supplier
- Centralized pricing, caching, filters, sorting, and pagination
- Coupon and promotional-deal rules

### Release C - Booking MVP

- Booking workflow, idempotency, status history, and reconciliation
- Cancellation quote and cancellation
- Test payment orchestration
- Queued notifications and generated documents

### Release D - Operations and portfolio polish

- Admin APIs and audit trail
- Revenue reporting
- Security hardening
- Load testing and documented results
- Demo UI, deployment, architecture diagrams, and case study

## 2. Current assumptions

These are working assumptions, not facts:

- This is initially a single-business hotel platform, not a multi-tenant marketplace.
- English and GBP are the first locale/currency, but money and text models will not block later expansion.
- We will use a deterministic mock supplier until authorized credentials exist.
- Stripe will run only in test mode during portfolio development.
- The first implementation will be a modular monolith, with clear internal boundaries.
- PostgreSQL is the system of record and Redis is disposable cache infrastructure.
- Search-cache expiry will use configurable TTL rather than a destructive daily global deletion job.
- Administrative functionality is not part of the first searchable-catalogue increment.
- No real customer personal or payment data will be used.

## 3. Explicit exclusions from the first increment

- Flights, transfers, car hire, and package holidays
- Multi-supplier ranking or failover
- Loyalty points and customer reviews
- Real-money payments
- Production hotel-supplier certification
- Native mobile applications
- A full content-management system
- Advanced finance/accounting exports
- Microservices, Kubernetes, and Kafka unless a measured need emerges

## 4. High-risk areas

| Risk | Why it matters | Planned response |
|---|---|---|
| Duplicate booking/payment | Retries after timeouts can charge or book twice | Idempotency, unique constraints, provider keys, reconciliation |
| Price changes | Availability prices can become stale before booking | Revalidation, price snapshot, explicit acceptance policy |
| Unknown supplier outcome | Timeout does not prove failure | Pending/unknown states; query/reconcile before retry |
| Incorrect price arithmetic | Rounding/order mistakes lose money and trust | Decimal money type, centralized calculation, rule tests |
| Stale static data | Searches can reference removed or changed properties | Staged versioned import and atomic publication |
| Promotion inconsistency | Random/cached deals can be unfair or unrepeatable | Deterministic selection, audit reason, explicit invalidation |
| Personal-data leakage | Bookings contain identity and contact information | Data minimization, redaction, authorization, retention policy |
| Payment compliance | Handling card data expands security obligations | Hosted tokenization and provider test components |
| Supplier/API access | Credentials, IP allowlisting, and certification are external dependencies | Adapter plus mocks; isolate certification work |
| Unbounded scope | Admin, payment, frontend, and operations are easily hidden in “booking” | Release boundaries and written change control |

## 5. Open product questions

### Search and pricing

1. Which filters and sorting options are mandatory?
2. Is the displayed lowest price per room, per night, or total stay including all rooms?
3. In what order are markup, discounts, booking fee, and tax applied?
4. What currency-conversion and rounding rules apply?
5. How stale may cached availability be?
6. What should customers see when only part of the supplier response is usable?

### Discounts

7. What exactly makes a booking “last minute”?
8. Are weekly deals chosen per city, country, or search destination identifier?
9. Must the chosen properties stay fixed for a calendar week and timezone?
10. Can promotions have budgets, usage limits, customer limits, or property exclusions?
11. What happens when a coupon becomes inactive after search but before booking?

### Booking and cancellation

12. Can a guest book without an account?
13. What is the exact booking state machine?
14. How long may a traveller take between details and booking?
15. What price-change threshold requires new consent?
16. Are partial cancellations or room-level cancellations allowed?
17. What happens when the supplier confirms but our response to the customer fails?
18. What manual support workflow exists for an unknown or inconsistent outcome?

### Payments

19. Is payment authorized before or after the supplier booking attempt?
20. When is authorization captured, and what happens if capture fails?
21. Are partial refunds supported?
22. How is a UK-issued card determined, and what happens for an ineligible card?
23. What authentication/3DS behavior is required?

### Operations and compliance

24. Which users and roles exist?
25. What personal-data retention and deletion rules apply?
26. What load, latency, uptime, recovery, and error-rate targets are required?
27. Which events require audit records and alerts?
28. Where will the application be deployed?
29. What is the source of truth for monthly revenue and refund timing?
30. Which geographic catalogue entries must be excluded, and why?

## 6. Decision gates

- Do not finalize database design until booking/payment states and price composition are agreed.
- Do not finalize caching until keys, staleness, invalidation, and performance targets are agreed.
- Do not integrate real payment credentials until the safe data flow is reviewed.
- Do not estimate production certification as ordinary coding; it depends on supplier access and feedback.
- Do not call the system production-ready until security, privacy, recovery, observability, and load targets are verified.
