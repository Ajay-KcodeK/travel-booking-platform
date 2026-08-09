# ADR-008: Select the Phase 2 technical baseline

Status: Accepted

Date: 2026-08-09

## Context

Vertical Slice 1 requires a supported Java/Spring baseline, repeatable build, modular-boundary verification, PostgreSQL integration, module-owned migrations, HTTP provider adapter, API documentation, observability, and container-backed integration tests.

The local machine currently has Java 17.0.14, Maven 3.9.9, Docker 28.3.3, and Git 2.45.1. Current official documentation was checked immediately before this decision:

- Spring Boot 4.1.0 is a stable release, requires Java 17+, supports through Java 26, and supports Maven 3.6.3+.
- Java 21 is a long-term-support release and is supported by Spring Boot 4.1.
- Spring Modulith 2.1.0 is the stable line aligned with Spring Boot 4.1 and supports runtime/module verification and module tests.
- PostgreSQL 18.4 is the current minor of the supported PostgreSQL 18 major line.
- Spring Boot supports Liquibase and recommends using one schema-initialization mechanism.
- springdoc-openapi 3.0.3 supports Spring Boot 4.

## Decision

Use:

- Java 21 language/runtime baseline;
- Spring Boot 4.1.0;
- Spring Modulith 2.1.0 using its BOM;
- Maven with Maven Wrapper; local Maven 3.9.9 is acceptable for bootstrap;
- PostgreSQL 18.4 for the pinned local/test baseline;
- Spring Data JPA for module-owned persistence, with Hibernate schema generation disabled and validation enabled;
- Liquibase with a root YAML changelog and module-owned formatted SQL changelogs;
- Spring Modulith verification/tests as the primary module-boundary mechanism;
- focused ArchUnit rules only where they add constraints not expressed by the Modulith model;
- Spring MVC and Bean Validation for the public HTTP API;
- Spring `RestClient` behind the supplier adapter port;
- springdoc-openapi 3.0.3 for OpenAPI generation/UI;
- Spring Boot Actuator and Micrometer for health/metrics;
- JUnit platform managed by Spring Boot plus Spring Boot Test, Spring Modulith Test, and Testcontainers PostgreSQL;
- Docker Compose for PostgreSQL and the controlled local supplier mock;
- package root `com.ajay.travelbooking`;
- IntelliJ IDEA as the documented local IDE workflow, without committing user-specific IDE state;
- no Lombok, MapStruct, message broker, Redis, security server, or frontend dependency in Slice 1.

Versions managed by the Spring Boot and Spring Modulith BOMs will not be repeated unless compatibility requires an explicit override.

## Consequences

- The project uses Java 21 LTS and the aligned current Spring generation.
- Local development uses a Java 21 JDK selected in IntelliJ; container builds provide the same Java version.
- Spring Boot 4 uses current Spring/Jakarta APIs, which is valuable learning but differs from older Boot 2/3 tutorials.
- Maven Wrapper makes CI/developer Maven behavior reproducible.
- Liquibase formatted SQL keeps schema changes explicit while its root changelog preserves module ownership and deterministic ordering.
- JPA remains internal to each module; public module APIs never expose entities.
- Modulith verification enforces the main dependency model; duplicate architecture tooling is avoided.
- Slice 1 remains intentionally small and does not pull future infrastructure into the build.

## Rejected alternatives

### Java 17

Supported by Spring Boot, but Java 21 better matches the learner's intended toolchain and modern production baseline.

### Java 25

Supported by the selected Spring generation, but the learner already uses Java 21. Matching that familiar LTS lowers setup friction and keeps the portfolio broadly deployable. Preview features remain out of scope.

### Spring Boot 3.5

Stable and widely deployed, but the aligned Boot 4.1/Modulith 2.1 generation is now stable. This project has no legacy dependency preventing adoption.

### Gradle

Capable, but Maven is already installed, familiar to the learner, officially supported, and sufficient. A second build-language learning curve adds no product value.

### Flyway

Capable and well integrated, but Liquibase matches the learner's existing experience. A root changelog plus module-owned formatted SQL retains explicit PostgreSQL learning and schema ownership.

### Kafka/RabbitMQ

Not justified by Slice 1 or accepted throughput; ADR-004 already selects PostgreSQL-backed durable work.

## Verification

- Maven build must report Java 21.
- Dependency tree must show Spring Boot 4.1.0 and Spring Modulith 2.1.0 without conflicting Spring versions.
- Application must start against PostgreSQL 18.4 using Liquibase only; Hibernate validates rather than creates schema.
- Module verification and Testcontainers integration tests must pass.
- Generated OpenAPI must load and match API tests.

## Revisit when

Official support, security advisories, dependency incompatibility, deployment platform constraints, or measured implementation evidence invalidates the chosen combination. Patch/minor upgrades within compatible lines are routine maintenance; major changes require impact review.

## Official references checked

- [Spring Boot 4.1 system requirements](https://docs.spring.io/spring-boot/system-requirements.html)
- [Spring Modulith 2.1 runtime and module-aware Flyway support](https://docs.spring.io/spring-modulith/reference/runtime.html)
- [Spring Modulith module fundamentals](https://docs.spring.io/spring-modulith/reference/fundamentals.html)
- [OpenJDK 21 project](https://openjdk.org/projects/jdk/21/)
- [PostgreSQL versioning policy](https://www.postgresql.org/support/versioning/)
- [Spring Boot database initialization and Liquibase guidance](https://docs.spring.io/spring-boot/how-to/data-initialization.html)
- [Liquibase formatted SQL changelogs](https://docs.liquibase.com/community/user-guide-5-0-2/sql-changelog-example)
- [springdoc-openapi for Spring Boot 4](https://springdoc.org/v4/)
