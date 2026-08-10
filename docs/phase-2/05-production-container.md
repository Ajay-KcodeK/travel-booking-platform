# Production container checkpoint

## Outcome

The application can now be built into a self-contained Linux container and run with its PostgreSQL and synthetic supplier dependencies through Docker Compose. The container does not depend on IntelliJ, a host-installed JDK, or a host-installed Maven.

## Image design

The production `Dockerfile` uses two stages:

1. The build stage uses the pinned Maven and Java 21 toolchain, resolves dependencies in a cacheable layer, packages the application, and extracts Spring Boot's layered jar.
2. The runtime stage contains the Java 21 runtime, the extracted application layers, and `curl` for the image health check. It does not contain Maven, project source code, tests, or the local dependency cache.

The dependency, Spring Boot loader, snapshot dependency, and application layers are copied separately. Dependencies therefore remain reusable when only application code changes.

## Runtime security

The image and Compose service apply several independent controls:

- the application runs as the numeric non-root identity `10001:10001`;
- the root filesystem is read-only when run through Compose;
- `/tmp` is the only writable in-memory filesystem;
- all Linux capabilities are dropped;
- privilege escalation is disabled;
- database and supplier settings enter through runtime environment variables;
- the Docker build context excludes local environment files, certificates, private source documents, IDE metadata, and generated output.

The password shown in Compose is only a local throwaway default shared with the local PostgreSQL container. A deployed environment must inject its real credential through its secret manager; it must never bake a credential into the image or commit one to Git.

If a developer's network performs HTTPS inspection, the build stage accepts an optional BuildKit secret named `corporate_ca`. The secret is mounted only for the certificate-import command and is unavailable to later commands. It is not copied into an image layer or the final runtime image. Machine-specific Compose overrides and certificate files remain ignored by Git.

## Liveness and readiness

The application exposes two minimal probes on its main port:

- `/livez` reports whether the process's internal application state is healthy. It deliberately excludes PostgreSQL and supplier calls so an external outage does not trigger a restart loop.
- `/readyz` reports whether the instance should receive traffic. It includes Spring's readiness state and the database health indicator because this slice cannot correctly serve catalogue search without PostgreSQL.

Health responses keep component details hidden. The image health check calls `/readyz`, while an orchestrator can use `/livez` separately when deciding whether to restart the process.

## Local commands

Keep using the dependency-only mode while running the application from IntelliJ:

```text
docker compose up -d --wait
```

Start the complete containerized stack instead with:

```text
docker compose --profile full-stack up -d --build --wait
```

Then verify:

```text
http://localhost:8080/livez
http://localhost:8080/readyz
http://localhost:8080/api/v1/destinations/autocomplete?query=Lo&limit=10
```

Stop the stack without deleting PostgreSQL data:

```text
docker compose --profile full-stack down
```

Do not add `-v` unless deleting the local database volume is intentional.

## Automated protection

The Java test suite verifies both probe endpoints using a real Testcontainers PostgreSQL instance. GitHub Actions also builds the production image after Maven verification, preventing Dockerfile breakage from silently reaching `main`.
