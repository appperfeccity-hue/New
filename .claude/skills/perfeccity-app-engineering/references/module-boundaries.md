# Module Boundaries

Authoritative architecture: `docs/architecture/G4-project-structure-spring-modulith-architecture-v1.0-corrigendum-C1.md` and `docs/architecture/modulith/`. Use the `spring-modulith` skill for mechanics.

## The rule

One modular monolith. Each module exposes a **public `api/`** and hides a **private `internal/`**. Cross-module access goes through the public API (or published events), never into another module's `internal`.

```
com/perfeccity/wallcraft/
  product/   { api/ , internal/ }   # Product Truth
  design/    { api/ , internal/ }   # Design Truth
  project/   { api/ , internal/ }   # Project Truth
  bomcalculation/ { api/, internal/ }  # shared capability
  tps/       { api/ , internal/ }   # shared capability
  security/  { api/ , internal/ }   # technical
  infrastructure/ { api/, internal/ } # technical
```

## Allowed vs forbidden

- ✅ `project/internal` calls `product/api` to read a SKU's attributes.
- ✅ A module publishes a domain event; another module's listener reacts (see `spring-modulith` events / outbox).
- ❌ `design/internal` imports `product/internal` (reaching into private implementation).
- ❌ Exposing a repository as a public API type.
- ❌ Circular dependencies between modules.

## Business authority vs shared capability vs technical

- **Business authority modules (exactly three):** `product`, `design`, `project`. Only these own business truth.
- **Shared capabilities:** `bomcalculation`, `tps`. They *compute* / *document*; they do not own independent business truth. `bomcalculation` must not become an alternative geometry authority. `tps` must not become an alternative Project authority.
- **Technical modules:** `security`, `infrastructure`. Adapters and cross-cutting concerns; no business truth.
- `@wallcraft/babylon-core` is a shared, stateless rendering foundation (frontend). It must not own product/design/project data (`babylon-engineering.md`).

## Verification

Architecture conformance is a **test**, not a convention. Add/keep a Spring Modulith verification test:

```java
@Test
void verifiesModuleStructure() {
    ApplicationModules.of(WallcraftApplication.class).verify();
}
```

Run it in Stage 5 for any cross-module change. The repo already has `backend/src/test/.../architecture/ArchitectureTest.java` and `BoundaryRulesTest.java` (one uses `ApplicationModules.of(...)`); run them for any cross-module change. Confirm the application class name against the tree before relying on a specific entry point.

## New dependency = architectural decision

Adding a module-to-module dependency (or an `allowedDependencies` entry in a `package-info.java`) changes the architecture. Treat it as a Stage 2/3 decision: specify it, justify it, and get it approved. Do not add it silently to make a feature compile.

## Microservice decomposition

Splitting any module (e.g. Project) into a separate service is an **architecture redesign** conflicting with the approved modular-monolith decision. Do not do it as a refactor. Identify the conflict, state that it requires explicit governance approval, and stop. (Eval Scenario F.)
