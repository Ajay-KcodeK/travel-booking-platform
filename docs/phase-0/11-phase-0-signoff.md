# Phase 0 Sign-off

Status: Complete

Accepted: 2026-08-06

## 1. Accepted baseline

The following are approved as the working baseline for the portfolio MVP:

- Product vision, actors, customer journey, and product boundary
- Functional and non-functional requirements catalogue
- MVP versus deferred scope
- Modular-monolith starting strategy
- GBP pricing composition, rounding, quotes, and price-change policy
- Coupon, weekly-deal, and last-minute promotion semantics
- Idempotent booking and cancellation workflows
- Separate booking and payment state models
- Retry classification, reconciliation, and transactional outbox policy
- Guest and staff access model
- Payment, webhook, secrets, logging, privacy, audit, and abuse-control baseline
- Measurable performance targets and layered automated-test strategy
- Range-based delivery estimate and learning cadence

## 2. Phase 0 exit criteria result

| Criterion | Result |
|---|---|
| MVP and later scope are distinguishable | Passed |
| Major workflows and failure outcomes are described | Passed |
| Assumptions and external dependencies are visible | Passed |
| Requirements are identifiable and testable | Passed |
| Security and personal-data baseline is documented | Passed |
| Performance statements are measurable | Passed |
| Estimate is based on work and risk rather than budget arithmetic | Passed |
| Architecture has enough input to begin | Passed |

## 3. Deliberately deferred decisions

These do not block portfolio architecture, but must be resolved before a real production launch:

- Real hotel-supplier credentials, account options, IP allowlisting, provider behavior, and certification
- Production identity provider and organization-specific staff access process
- Legally approved personal, financial, audit, document, and backup retention periods
- Production infrastructure, regions, availability, recovery, and encryption/key-management design
- Real payment merchant account, Strong Customer Authentication, card eligibility, dispute, and accounting processes
- Final business ownership of promotion funding, revenue recognition, refunds, and manual approvals
- Exact frontend scope and accessibility/product-design requirements

## 4. Change-control rule

Phase 0 is a baseline, not a prison. A later change is allowed when we record:

1. what changed and why;
2. which requirement, rule, API, data, test, security, and estimate areas are affected;
3. the decision and trade-off;
4. the migration or compatibility plan where necessary.

This prevents hidden scope changes and keeps the portfolio explanation honest.

## 5. Phase 1 entry objective

Design the smallest architecture that satisfies the accepted baseline. Phase 1 will produce:

- system context and container views;
- module responsibilities and dependency rules;
- synchronous and asynchronous interaction choices;
- initial domain boundaries and state ownership;
- database/cache/provider boundaries;
- deployment/runtime view;
- architecture decision records;
- a thin vertical-slice implementation plan.

No module is separated, database table introduced, cache added, or library selected merely because it is fashionable. Each choice must connect to an accepted requirement or risk.
