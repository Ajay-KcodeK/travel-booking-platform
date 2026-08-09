# Phase 2 local development

## IntelliJ IDEA setup

1. Open the repository folder in IntelliJ IDEA.
2. When IntelliJ detects `pom.xml`, choose **Load Maven Project**.
3. Open **File > Project Structure > Project** and select a Java 21 JDK.
4. Open the Maven tool window and use **Reload All Maven Projects**.
5. Start PostgreSQL and the supplier mock with `docker compose up -d`.
6. Run `TravelBookingApplication` from IntelliJ.

Do not select Java 17 or Java 25 for this project. The Maven Enforcer rule intentionally stops builds that use a different Java major version, preventing “works on my machine” differences.

## Why these tools have different jobs

- **Java 21** is the language and runtime.
- **IntelliJ IDEA** is the editor, debugger, and convenient local launcher.
- **Maven Wrapper** downloads dependencies, compiles, tests, and packages repeatably.
- **Liquibase** applies versioned database changes and records which changesets ran.
- **Hibernate** maps Java entities to tables and validates the migrated schema; it does not create the schema.
- **Docker Compose** runs PostgreSQL and the fake supplier consistently without installing them directly.

The application should never depend on IntelliJ to work. The same Maven commands must succeed from a terminal and in future continuous integration.
