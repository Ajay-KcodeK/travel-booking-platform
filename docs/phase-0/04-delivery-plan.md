# Delivery Plan and Defensible Estimate

Status: Range estimate for planning. It is not a fixed-price commitment.

## 1. Estimation method

An honest estimate is produced from deliverables, dependencies, unknowns, and quality expectations. It is not calculated by dividing the client's budget by a desired hourly rate.

Use ranges while discovery is incomplete. Narrow a range only after API contracts, acceptance criteria, failure behavior, and external access are understood.

## 2. Estimated engineering effort

| Workstream | Estimated hours |
|---|---:|
| Discovery, workflows, requirements, and acceptance criteria | 16-28 |
| Foundation, migrations, containers, CI conventions, observability | 30-50 |
| Static catalogue import and synchronization | 35-55 |
| Search, details, cache, filtering, sorting, pagination | 55-85 |
| Pricing, markup, coupons, and promotional deals | 40-65 |
| Booking, cancellation, idempotency, retry, reconciliation | 70-110 |
| Test payment orchestration and webhooks | 40-65 |
| Notifications and PDFs | 25-40 |
| Admin APIs, audit, and revenue reporting | 45-75 |
| Cross-cutting automated tests, load tests, docs, and hardening | 55-90 |
| **Backend total** | **411-663** |

This range assumes one experienced engineer, a mock supplier first, and a defined scope. A learner should not convert these hours directly into a deadline: learning, experimentation, review, and rework are intentional parts of this project.

A demo frontend, cloud deployment, or real supplier certification must be estimated separately.

## 3. Why the earlier 60-70 hour estimate was unsafe

At that size, there is barely enough time to implement happy-path endpoint demonstrations. It does not realistically cover discovery, ambiguous external outcomes, idempotency, payment safety, scheduled imports, promotion correctness, automated integration tests, load tests, documentation, and deployment quality.

## 4. Milestone rule

Each milestone must produce a runnable vertical slice, not merely a layer or a collection of unfinished classes.

Example: the search milestone is complete when a request enters the public API, is validated, reaches a mock supplier, is transformed and priced, is cached correctly, returns documented errors, produces metrics, and is verified by automated tests.

## 5. Suggested learning cadence

For every milestone, we will repeat this loop:

1. Explain the business problem and terminology.
2. Draw the request/data/failure flow.
3. List decisions and alternatives.
4. Define acceptance criteria and tests first.
5. Implement the smallest vertical slice.
6. Run tests and inspect behavior.
7. Refactor only with evidence.
8. Record what was learned and how to explain it in an interview.

## 6. Phase 0 exit criteria

Phase 0 is complete when:

- MVP and later scope are agreed;
- major workflows and failure outcomes are described;
- open questions are answered or recorded as accepted assumptions;
- functional and non-functional requirements are testable;
- risks and external dependencies are visible;
- effort ranges and milestone boundaries are defensible;
- we can explain why the proposed architecture will serve the requirements.
