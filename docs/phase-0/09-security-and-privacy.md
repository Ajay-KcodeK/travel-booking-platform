# Security and Privacy Review

Status: Accepted on 2026-08-06

This is an engineering baseline for the portfolio MVP, not legal advice or a production compliance certification. Production retention, tax-record, privacy, and payment obligations require review for the actual business and jurisdictions.

## 1. Data classification

| Class | Examples | Handling |
|---|---|---|
| Public | Destination names, hotel descriptions, facilities | Cacheable; still validate/sanitize supplier content |
| Internal | Markup rules, supplier identifiers, job metrics | Authenticated staff access; exclude from public responses |
| Personal | Guest name, email, phone, stay dates, child ages | Minimize, authorize, redact, retain only as needed |
| Sensitive security data | Password hashes, API keys, tokens, webhook secrets | Never log; store only using appropriate hashing/secret storage |
| Payment data | Provider token/reference, amount, status | Store minimum required metadata; raw card data never enters our backend |

Hotel stay details can be privacy-sensitive even when they are not payment credentials.

## 2. MVP identities

### Traveller

Guest checkout is supported without a permanent customer account.

After booking, the traveller receives a cryptographically random, short-lived, single-purpose manage-booking token through the verified booking email. The public booking reference alone is never sufficient authorization because references can be guessed, leaked, or observed.

Sensitive actions use step-up verification:

- Request manage link using booking reference plus matching email.
- Return the same generic response whether or not the booking exists, preventing account/booking enumeration.
- Send a time-limited, one-time or tightly scoped token by email.
- Require a fresh cancellation quote and confirmation before cancellation.

### Staff

Administrative and operations access requires authenticated staff identity and role-based authorization.

Proposed roles:

| Role | Allowed responsibility |
|---|---|
| `BOOKING_SUPPORT` | View necessary booking details, resend notifications, inspect history |
| `OPERATIONS` | Investigate reconciliation/static-sync failures and trigger approved recovery actions |
| `COMMERCIAL_ADMIN` | Manage markup, booking fee, coupons, and deal configuration |
| `FINANCE` | Inspect payment/refund state and initiate permitted financial actions |
| `SYSTEM_ADMIN` | Manage staff access and technical configuration; not automatically a business approver |

Roles do not receive unrestricted database access. High-risk actions such as manual refunds or access-role changes are audited and can later require two-person approval.

For local development, an isolated development identity provider/profile may be used. Production-style code must not contain a hard-coded admin password or authentication bypass.

## 3. Authorization rules

- Default deny: an endpoint/action is inaccessible unless explicitly granted.
- Verify ownership or role on every object access, preventing insecure direct object reference (IDOR).
- Search responses never expose guest or booking data.
- A traveller manage token is scoped to one booking and a small set of actions.
- Staff search results reveal only the fields needed for the role; detailed PII requires an explicit action.
- Static-data job control and promotion configuration are not public endpoints.
- Generated PDFs use the same authorization as the underlying booking and must not have permanent public URLs.

## 4. Authentication and session baseline

- Use established Spring Security components; do not design custom cryptography.
- Prefer standards-based staff authentication (OIDC/OAuth 2.0) when deployed.
- If passwords are demonstrated locally, store only adaptive salted hashes (Argon2id or bcrypt), never reversible passwords.
- Access credentials are short-lived; refresh/session revocation behavior is explicit.
- Cookies, if used, are `Secure`, `HttpOnly`, and use an appropriate `SameSite` policy; state-changing cookie-authenticated requests require CSRF protection.
- CORS is an explicit allowlist, not `*` with credentials.
- Authentication and manage-link attempts are rate-limited.

## 5. Payment and webhook baseline

- Browser/mobile client collects payment details through provider-hosted components.
- Backend receives only provider tokens/intent identifiers, never primary card number or security code.
- Webhook signature is verified against the raw request body before processing.
- Webhook event IDs are deduplicated and processing is restart-safe.
- Amount, currency, booking identity, environment, and expected provider account are verified; a signed webhook is not automatically a valid business transition.
- Test and production credentials/data are strictly separated.
- Logs contain only safe provider reference fragments where necessary.

## 6. Input, output, and supplier-content safety

- Validate request types, sizes, ranges, formats, and cross-field rules at the boundary.
- Use parameterized persistence; never concatenate untrusted input into queries.
- Allowlist sortable/filterable fields rather than treating them as arbitrary query fragments.
- Sanitize or safely render supplier-provided descriptions because external content may contain markup.
- Treat image/document URLs as untrusted. Backend fetching requires scheme/host/size/timeout controls to reduce SSRF and resource-exhaustion risk.
- Prevent spreadsheet-formula injection if operational data is exported later.
- Escape dynamic PDF/email fields through the chosen template/rendering mechanism.
- Reject mass assignment: API clients cannot set internal status, net price, role, audit, or provider-reference fields.

## 7. Logging and observability rules

Never log:

- raw card data or payment tokens;
- passwords, bearer tokens, API keys, webhook secrets, or manage-booking tokens;
- complete booking request/response bodies;
- full email/phone where a masked or internal identifier is enough;
- PDF/email document contents containing PII.

Do log safely:

- correlation ID, internal booking ID, operation name, state transition, duration, outcome category, retry/reconciliation attempt, and non-sensitive error code;
- actor identity and reason for administrative changes;
- security-relevant failures without revealing whether a booking/email exists.

Log access itself must be restricted because metadata can still be sensitive.

## 8. Data minimization, retention, and deletion

- Collect only fields required by the supplier, payment flow, customer communication, or approved operations.
- Keep mutable traveller contact data separate from immutable commercial price/audit snapshots.
- The portfolio environment uses synthetic data only.
- Portfolio test/demo personal data is automatically anonymized or deleted 30 days after checkout/cancellation, configurable for testing.
- Production retention periods remain a documented open decision requiring business/legal approval; do not claim that the demo period satisfies real accounting or privacy law.
- Deletion must cover the primary database, generated files, caches, search indexes, and operational replicas where applicable.
- Backups require a documented expiry and restoration procedure; deletion behavior after restore must be considered.

## 9. Secrets and environment security

- Secrets come from environment-specific secret injection and never source control or committed configuration.
- Repository contains safe example values only.
- Separate credentials and databases for local, test, staging, and production environments.
- Apply least-privilege database and external-provider credentials.
- Rotate exposed credentials and record the incident; deleting a committed secret is not enough.
- Containers run as non-root where feasible, use minimal maintained images, and expose only required ports.

## 10. Abuse controls

- Rate-limit autocomplete, availability, coupon validation, manage-link, booking, cancellation, and administrative operations differently.
- Put strict room/guest/date/property limits on supplier-bound searches.
- Use request-body and generated-document size limits.
- Protect booking creation with idempotency plus velocity/risk controls.
- Do not reveal coupon configuration through unlimited guessing responses.
- Apply timeouts and concurrency limits to external calls and scheduled imports.

## 11. Audit requirements

Audit records are append-oriented and include actor, action, target, timestamp, correlation ID, reason where required, and safe before/after values.

Audit at minimum:

- booking and cancellation state transitions;
- manual reconciliation actions;
- payment/refund actions without sensitive credentials;
- markup, fee, coupon, and deal changes;
- staff role/access changes;
- static-data manual runs and exclusion-policy changes;
- access to especially sensitive booking documents where practical.

Application audit trails are not a substitute for provider records or legally required accounting records.

## 12. Security verification

- Unit and integration tests for authorization rules and ownership checks
- Tests proving sensitive fields do not appear in public responses or standard logs
- Duplicate/replayed/invalid webhook tests
- CSRF/CORS tests for the selected client authentication style
- Rate-limit and enumeration-resistance tests
- Malicious supplier markup and URL tests
- Dependency and container vulnerability scanning in the delivery pipeline
- Secret scanning
- Backup/restore and deletion-job exercises before production claims
- Manual threat-model review for booking, payment, cancellation, admin, and static import flows

## 13. Review decision

Accepting this baseline locks the MVP security posture. Production identity-provider choice, legal retention, infrastructure encryption/key management, and formal compliance scope remain deployment/business decisions.
