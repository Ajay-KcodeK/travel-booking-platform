# ADR-007: Store generated documents in S3-compatible object storage

Status: Accepted

Date: 2026-08-06

## Context

Confirmation, cancellation, receipt, and refund PDFs must be accessible to multiple application replicas and retried notifications. Local container filesystems are disposable; storing large binaries in PostgreSQL complicates database growth/backups.

## Decision

Store generated document objects in S3-compatible storage using non-guessable keys. Store metadata, authorization linkage, checksum, template version, and object reference in PostgreSQL. Use MinIO locally; production vendor remains open.

## Consequences

- Documents are shareable across replicas and survive container replacement.
- Object storage becomes an operational dependency, but document work can remain pending without changing booking truth.
- Authorized access, lifecycle/retention, encryption, checksum, and orphan cleanup need implementation.

## Revisit when

Document volume, legal retention, immutability, generation-on-demand, or provider capabilities require a different storage model.
