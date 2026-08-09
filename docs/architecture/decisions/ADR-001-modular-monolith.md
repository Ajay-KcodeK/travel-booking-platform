# ADR-001: Start with a modular monolith

Status: Accepted

Date: 2026-08-06

## Context

One small team will build an integration-heavy MVP. The modules have different business responsibilities but no demonstrated requirement for separate team ownership, deployment, technology, or scaling. Microservices would add network, consistency, deployment, observability, security, and test boundaries.

## Decision

Build one Spring Boot deployable with enforced business-module boundaries. It may run API and worker process modes from the same artifact. Horizontal application scaling does not require module extraction.

## Consequences

- Simple local development and deployment.
- Local transactions remain available within one module.
- Boundaries require automated verification because process separation does not enforce them.
- A poorly governed implementation could still become a tangled monolith.

## Revisit when

A module demonstrates independent team ownership, scaling, deployment cadence, failure/security isolation, or technology requirements that outweigh distributed-system cost.
