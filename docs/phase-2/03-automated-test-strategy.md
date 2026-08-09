# Phase 2 automated test strategy

## Purpose

The first catalog slice was verified manually before this test suite existed. The automated pyramid now makes its business rules, persistence behavior, supplier mapping, HTTP contract, and complete use case repeatable.

## Test layers

### Unit tests

`CatalogTextNormalizerTest` and `CatalogSnapshotValidatorTest` execute without Spring, Docker, a database, or a network. They protect search normalization and supplier-data validation with fast, focused feedback.

### PostgreSQL integration tests

`CatalogPublicationIntegrationTest` starts PostgreSQL 18.4 through Testcontainers. Spring Boot connects the application to that disposable database, Liquibase applies every production changeset, and Hibernate validates the resulting schema.

The tests verify:

- idempotent handling of an already-published supplier version;
- one active-catalog pointer;
- durable destination and outbox rows;
- atomic version switching;
- `PUBLISHED` to `SUPERSEDED` lifecycle changes;
- stable public destination IDs across supplier catalog versions;
- autocomplete reads exclusively from the active version.

### Supplier adapter tests

`HttpCatalogSourceTest` uses Spring's HTTP mock server. It verifies the external JSON mapping, unknown supplier-type handling, and server-error behavior without a real supplier or internet connection.

### MVC contract tests

`DestinationAutocompleteControllerTest` uses Spring Boot 4's focused MVC test module. It verifies status codes, response JSON, validation problem details, limits, and correlation headers while replacing the catalog port with a mock.

### End-to-end slice test

`CatalogSliceEndToEndTest` loads the complete Spring application with disposable PostgreSQL. It supplies a synthetic snapshot through the source port, runs synchronization, commits catalog/outbox state, and calls the traveller API through MockMvc.

## Running in IntelliJ IDEA

1. Ensure Docker Desktop is running.
2. Stop or keep the manually launched application as preferred; tests do not use its port or database.
3. Right-click `src/test/java` and choose **Run 'All Tests'**.
4. IntelliJ must use the project Java 21 SDK.

Testcontainers chooses a random PostgreSQL port. It never truncates or changes the Compose database used by the manually running application.

## Running from a Java 21 terminal

```text
./mvnw test
```

On Windows PowerShell:

```text
.\mvnw.cmd test
```

Docker Desktop must be running, but `docker compose up` is not required for the tests.

## Defects found by the pyramid

### Null supplier entry failed before validation

`List.copyOf` rejected a null destination before the validator could produce a controlled catalog rejection. The snapshot now remains immutable while allowing validation to report malformed supplier entries safely.

### Unknown supplier type escaped validation

`Enum.valueOf` threw directly for an unknown external type. The adapter now maps it to invalid domain input so the accepted validation boundary decides whether publication is allowed.

### Assigned UUID left catalog status at STAGED

Spring Data JPA merged a new entity with its application-assigned UUID and returned the managed instance. The publication service originally ignored that return value and mutated the detached instance, so PostgreSQL retained `STAGED`. The service now publishes the managed entity returned by `save`.

## Test design rules

- Test observable behavior, not private implementation details.
- Use real PostgreSQL for persistence behavior; do not substitute H2.
- Never call a real supplier from automated tests.
- Keep unit tests more numerous and faster than Spring context tests.
- A test must be deterministic and safe to repeat in any order.
- Every production defect receives a regression test before the fix is considered complete.
