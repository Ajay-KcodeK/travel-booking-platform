# ADR-003: Isolate external providers with ports and adapters

Status: Accepted

Date: 2026-08-06

## Context

Supplier, payment, email, storage, and identity providers have unstable/provider-specific contracts. Letting their SDKs/DTOs enter business code would couple domain behavior and public APIs to external choices and proprietary material.

## Decision

Business modules define narrow capability ports. Outer adapters implement those ports for synthetic/external suppliers, payment providers, email providers, object storage, and identity providers. Provider models are mapped at the adapter boundary.

## Consequences

- Domain tests use controlled fakes without provider SDKs.
- Provider replacement/certification work is localized.
- Mapping code is explicit and may appear repetitive.
- A generic “provider abstraction” must not erase business differences that actually matter.

## Revisit when

A provider capability cannot be represented honestly by the current port or multiple providers require a richer routing/capability model.
