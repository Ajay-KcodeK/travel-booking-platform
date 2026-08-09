# Phase 1: System Context

Status: Accepted on 2026-08-06

## 1. Lesson: architecture begins with boundaries

Before choosing tables, packages, queues, or cloud services, identify:

- who uses the system;
- what outcome they need;
- which external systems we depend on;
- what information crosses each boundary;
- which system is authoritative for each fact;
- where trust and failure boundaries exist.

This is the first level of the C4 model: a **system context** view. It treats the Travel Booking Platform as one system and deliberately hides its internal implementation.

## 2. System of interest

The **Travel Booking Platform** lets travellers discover hotel inventory, receive transparent prices and promotions, create and cancel bookings, and receive documents. It lets authorized staff configure commercial rules and resolve operational exceptions.

The platform owns its public contracts, commercial calculations, promotion rules, local booking workflow/history, audit records, and reconciliation work. It does not own hotel inventory, card networks, email delivery, or staff identity.

## 3. People

| Person | Uses the platform to |
|---|---|
| Traveller | Search, inspect, quote, book, receive documents, view cancellation charges, and cancel |
| Booking support | Find a booking, understand its history, and resend a notification |
| Operations staff | Investigate unknown supplier/payment outcomes and static-data failures |
| Commercial administrator | Configure markup, fees, coupons, and deals |
| Finance staff | Inspect payment/refund status and perform authorized financial actions |
| System administrator | Manage staff access and technical configuration |

These are responsibilities, not necessarily six people. One person may hold several roles in a small business, but authorization remains explicit.

## 4. External systems

| External system | We send | We receive | Authority/failure implication |
|---|---|---|---|
| Hotel supplier (synthetic mock first, generic provider adapter later) | Availability/detail criteria, booking/cancellation commands, stable affiliate reference | Catalogue data, live rates/terms, supplier booking and cancellation outcomes | Supplier is authoritative for inventory and supplier booking existence; network timeout may leave outcome unknown |
| Stripe test environment | Payment intent/authorization/capture/release/refund commands with provider idempotency identities | Payment status and signed webhook events | Stripe is authoritative for provider payment state; raw card details bypass our backend |
| Email delivery provider (local test provider first; SES-compatible adapter later) | Recipient, template result/document, stable message identity | Delivery acceptance/failure information | Email delivery is asynchronous and cannot define booking success |
| Staff identity provider | Authentication/authorization protocol requests | Verified staff identity and claims/tokens | Identity provider authenticates staff; platform still authorizes each business action |
| Map provider | Browser map/tile requests or limited configuration | Map imagery/geographic presentation | Map failure must not block search or booking |
| Analytics provider | Consent-approved browser events | Aggregate analytics | Analytics is optional and must not receive booking/payment secrets or unnecessary PII |

## 5. Context interactions

```mermaid
flowchart LR
    Traveller["Traveller"]
    Staff["Authorized staff"]

    subgraph PlatformBoundary["Travel Booking Platform"]
        Platform["Search, pricing, booking, payment orchestration, operations"]
    end

    Supplier["Hotel supplier\nMock first / provider adapter"]
    Stripe["Stripe\nTest mode"]
    Email["Email provider\nLocal test / SES adapter"]
    IdP["Staff identity provider"]
    Maps["Map provider"]
    Analytics["Analytics provider"]

    Traveller -->|"Search criteria, guest data, booking/cancellation intent, payment token reference"| Platform
    Platform -->|"Results, quotes, booking state, cancellation charges, manage links/documents"| Traveller

    Staff -->|"Authorized configuration and operational actions"| Platform
    Platform -->|"Booking/payment/job status and audit history"| Staff

    Platform <-->|"Catalogue, availability, details, booking, cancellation"| Supplier
    Platform <-->|"Authorize, capture, release, refund, signed events"| Stripe
    Platform -->|"Versioned notifications and documents"| Email
    Platform <-->|"Staff authentication and identity claims"| IdP
    Traveller -->|"Map presentation only"| Maps
    Traveller -->|"Consent-approved usage events"| Analytics
```

## 6. Trust boundaries

### Public client boundary

Traveller requests are untrusted. The platform validates size, format, ranges, cross-field rules, ownership tokens, rate limits, and idempotency before business processing.

### Staff boundary

Authentication by an identity provider does not grant every action. The platform enforces roles, booking/document access, commercial permissions, and audit requirements.

### Supplier boundary

Supplier data is untrusted input even when authenticated. Responses may be slow, malformed, incomplete, stale, duplicated, or inconsistent. Descriptions and URLs require safe handling.

### Payment boundary

Stripe-hosted components collect raw card data. Provider webhooks require signature, replay, amount, currency, environment, account, booking, and state validation.

### Notification boundary

Provider acceptance does not prove inbox delivery. Notification failures are isolated from confirmed booking truth and retried through the outbox workflow.

## 7. Source-of-truth decisions

| Fact | Authoritative system |
|---|---|
| Hotel catalogue source and live availability | Hotel supplier |
| Customer-facing markup, fee, promotion, and calculation explanation | Travel Booking Platform |
| Traveller-approved quote snapshot | Travel Booking Platform |
| Supplier booking existence/reference | Hotel supplier, mirrored and reconciled locally |
| Our booking workflow and audit history | Travel Booking Platform |
| Provider payment state | Stripe, mirrored and reconciled locally |
| Notification workflow/request history | Travel Booking Platform |
| Final provider delivery signal | Email provider |
| Staff authentication identity | Staff identity provider |
| Staff permission for a business action | Travel Booking Platform policy using verified identity/claims |

“Source of truth” does not mean we query the external provider for every screen. It tells us which record wins during disagreement and what reconciliation must verify.

## 8. Data that must not cross the wrong boundary

- Raw card number/security code never enters the platform backend.
- Supplier credentials and net commercial data never enter traveller responses.
- Guest PII and booking/payment details never go to analytics or maps.
- Internal reconciliation reasons and stack traces never enter public errors.
- Staff identity tokens never go to supplier, payment, email, map, or analytics providers.
- Proprietary supplier request/response documentation never enters the public portfolio repository.

## 9. Availability expectations by dependency

- Supplier unavailable: catalogue browsing may remain available, but live availability/booking cannot be falsely presented as current.
- Stripe unavailable: search remains available; new paid bookings pause or fail safely before supplier creation.
- Email unavailable: search/booking continue; notifications queue for retry.
- Identity provider unavailable: traveller flow continues; new staff login may be unavailable while existing-session behavior follows security policy.
- Map/analytics unavailable: core search and booking continue without them.

This prevents optional integrations from becoming accidental single points of failure for the booking business.

## 10. Review decision

Accept this context if the actors, external systems, ownership, and trust boundaries match the intended product. Internal modules, databases, Redis, workers, and deployment processes are deliberately absent; they belong to the next container/runtime view.
