# Backend Engineering

Stack: Java 21, Spring Boot 3.5.x, Spring Modulith, Maven, REST, PostgreSQL 16, Flyway, Testcontainers. Companion skills available in this environment: `spring-modulith`, `spring-boot-engineer`/`ecc:springboot-patterns`, `java-architect`, `ecc:jpa-patterns`, `postgres-pro`. Load them for mechanics; the rules below are WallCraft-specific.

## Conventions (follow the existing code, don't impose new style)

- Package layout: `com.perfeccity.wallcraft.<module>.{api,internal}`. Public types in `api`; implementation (entities, repositories, internal services, validators) in `internal`.
- Match the project's existing patterns for controllers, services, DTOs, mapping, and error handling before introducing anything new. Inspect a sibling module first.
- Keep repositories and JPA entities **out** of public APIs. Cross-module calls use the owning module's `api` or events.

## Where business rules live

- Domain invariants are enforced in the **domain/service + persistence** layers, not only in controllers and not only in the frontend. The hard invariants (`architecture-contract.md`) must hold even if a caller bypasses the UI.
- Authorization for mutating endpoints follows `security-engineering.md` (e.g. non-GET product endpoints restricted to ADMIN). Do not loosen an existing restriction to make a feature work.

## Implementation discipline (Stage 4)

- Smallest appropriate change. Preserve module boundaries. No unrelated refactoring in a feature change.
- Any persistence change → a new Flyway migration (`database-engineering.md`); never edit an applied migration.
- Add backend validation for every new invariant, with a matching frontend guard (`frontend-engineering.md`) — defense in depth, not either/or.
- Maintain backward compatibility where the contract/API requires it.
- Preserve reference identifiers (`sourceDesignId`, `sourcePublicationReference`, `configurationDesignId`).

## Verify (Stage 5)

- Build and test with the Maven wrapper against the real toolchain. Typical: `./mvnw -q verify` (whole app) or `./mvnw -q -pl <module> verify` for a module. Use Testcontainers-backed tests for persistence — do not fake the database.
- Run the Spring Modulith verification test for any cross-module change (`module-boundaries.md`).
- Record the **actual** output. If a build or test fails, report it with the output; never claim a pass you did not run (`evidence-management.md`).
- Do these runs in a disposable copy/branch when the task is investigation or audit — modify no source in a read-only task.

## Common WallCraft backend traps

- Deriving product role/classification in a service instead of reading the persisted Product Truth attribute (invariant 5/7).
- Storing a consumer's copy of product attributes on a design/project/BOM row (invariant 1).
- Letting a `project` service mutate authored placements (invariant 2).
- Allowing TPS generation without the protected-BOM check (invariant 3).
