# Continuous Integration

## Why this checkpoint exists

Running tests locally gives fast feedback, but it does not prove that the project works outside one developer's machine. Continuous Integration (CI) repeats the build on a clean, disposable GitHub-hosted runner whenever a pull request targets `main` and whenever code reaches `main`.

This protects the shared branch from environment-specific assumptions and gives reviewers evidence that the proposed code compiles and passes its automated checks.

## Pipeline contract

The workflow in `.github/workflows/ci.yml` performs one job named `Verify with Java 21`:

1. Check out the exact commit being evaluated.
2. Install the Eclipse Temurin distribution of Java 21.
3. Restore and save the Maven dependency cache using `pom.xml` as the cache key input.
4. Run `./mvnw --batch-mode --no-transfer-progress verify`.

`verify` is deliberately used instead of a command that only compiles the code. It runs Maven's earlier lifecycle phases, including compilation, automated tests, packaging, and verification checks.

The integration and end-to-end tests create a real PostgreSQL container with Testcontainers. GitHub-hosted Ubuntu runners provide Docker, so the CI environment exercises the same database and Liquibase behavior that the tests exercise locally. No database password, supplier credential, or repository secret is required.

## Trigger policy

The workflow runs for:

- pull requests targeting `main`, so failures are visible before merge;
- pushes to `main`, so the repository's final integrated state is checked;
- manual dispatches, so a maintainer can rerun it when diagnosing infrastructure issues.

Only read access to repository contents is granted. Concurrent runs for the same workflow and Git reference are grouped, and an obsolete run is cancelled when a newer commit arrives. A 20-minute job timeout prevents a stalled container or dependency download from consuming runner time indefinitely.

## How to read a result

- **Green check:** the clean runner built the project and all automated checks passed.
- **Red cross:** open the failed job, find the first failed step, and diagnose that root failure before merging.
- **Cancelled:** a newer commit replaced the run; inspect the newest run instead.

A passing workflow increases confidence, but it does not prove the absence of defects. Code review, security review, exploratory testing, and production observability still provide different kinds of evidence.

## Portfolio explanation

> I implemented a GitHub Actions CI pipeline for a Java 21 Spring Boot modular monolith. Every pull request is verified on a clean Linux runner using the Maven Wrapper. Unit, web, supplier-contract, integration, architecture, and end-to-end tests run automatically, with PostgreSQL supplied by Testcontainers and schema migrations applied by Liquibase.
