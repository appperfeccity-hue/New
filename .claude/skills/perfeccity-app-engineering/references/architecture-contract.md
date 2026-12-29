# Architecture Contract & Approved-Source Index

This reference tells you **where the authoritative rules live** and summarizes the non-negotiable architecture. Always read the live document in the repository before acting — this file can lag; the repository is authoritative.

## Architecture style

**Contract-Driven Modular Monolith.** One backend application, one PostgreSQL database, one modular monolith with explicit Spring Modulith boundaries and contract-driven integration between modules. Microservices are **not** permitted as an independent architectural redesign; proposing one requires explicit human governance approval (see Eval Scenario F).

Root project: `wallcraft-os` (`pom.xml`, root `package.json`).

## Technology baseline

- **Backend:** Maven, REST, Flyway and Testcontainers, with the versions below.

| Item | Main branch: use this | Approved target |
|---|---|---|
| Spring Boot | 3.5.16 | 4.1, built on `upgrade/spring-boot-4.1` at 4.1.4, not merged |
| Spring Modulith | 1.4.14 | 2.1.3 on the same branch |
| Java, PostgreSQL | 21, 16 | No change |

Write code for the main-branch versions. `backend/pom.xml` is the evidence. Approval of a target is not permission to upgrade.

- **Frontend:** React 19, TypeScript (`@wallcraft/frontend`).
- **3D / geometry:** Babylon.js via `@wallcraft/babylon-core`.
- **Infrastructure:** S3-compatible object storage, security, infrastructure adapters.

Do not introduce new technologies without evaluating architectural impact and obtaining approval where a material change is involved.

## Backend module map (verify against the tree before relying on it)

`backend/.../com/perfeccity/wallcraft/` contains these modules, each with a public `api/` and a private `internal/`:

| Module | Role |
|---|---|
| `product` | Product Truth (authoritative) |
| `design` | Design Truth (authoritative) |
| `project` | Project Truth (authoritative) |
| `bomcalculation` | Shared capability — BOM calculation (no business truth) |
| `tps` | Shared capability — technical planning documents (no Project authority) |
| `security` | Technical module — authentication/authorization |
| `infrastructure` | Technical module — adapters (storage, etc.) |

## Authoritative source index (read these; cite only what you have read)

Contracts — `docs/contracts/`:
- `README.md` — status of each contract.
- `g2-amendment-primary-product-role-v1.0.md` — Product Role. Its header still says "draft". The owner approved the implemented behaviour on 2026-12-28 (`docs/implementation/step-2-product-facts.md`).

Decision records — `docs/decisions/`:
- `engineering-decisions.md` — owner decisions (binding) **and** developer defaults (not approved). Check which one you are citing.
- `adr-ab-01-product-role-lock.md` — Product Role lock at publication. Its header still says "proposed". The owner approved it on 2026-12-28 (same step 2 document).

Implemented behaviour — `docs/implementation/`: what each approved build step does, with its authority and limits.

**Approved by the owner but not in this repository:** the first contract set of 2026-12-28 and specification v1.25. Do not cite their text as if you had read it. If a task depends on it, stop and ask for it.

**Not in this repository, and approval status not confirmed here:** a "rev10" of the Product Role contract, the Stage 1, 2, 3A, 3B and 3C records, `gd-3-q17-a08`, `q-6`, and the AR-1 to AR-5 record. Earlier versions of this skill cited them. Do not cite them.

Architecture — `docs/architecture/`:
- `G4-project-structure-spring-modulith-architecture-v1.0-corrigendum-C1.md` — project structure & module architecture.
- `docs/architecture/modulith/` — generated/maintained modulith documentation.

Other `docs/` areas: `api/`, `data-model/`, `business-workflows/`, `compliance/`, `audit/`.

> If a document you need is absent at the current commit (for example a migration or feature that exists only in a pending patch, not on the branch), treat it as **not in the repository** and say so. Do not describe unmerged or provisional work as if it were implemented.

## The seven hard invariants

Reproduced from `SKILL.md` so an agent that loads only this reference still has them. Full detail in the per-topic references.

1. **One Fact → One Authoritative Owner → Many Controlled Consumers.** Product ≠ Design ≠ Project Truth.
2. **Consultant placement immutability** (`project-truth.md`).
3. **Two BOM authorities only; Actual BOM PREPARE→VALIDATE→APPROVE→PROTECT; only protected → TPS** (`bom-and-tps.md`).
4. **TPS official title "TECHNICAL PRODUCTION SPECIFICATION — NOT A COMMERCIAL QUOTATION" (must retain the clause); no quotation logic; generation/regeneration/association kept as distinct concerns** (`bom-and-tps.md`).
5. **Product Role & classification are independent Product Truth attributes — never inferred; consistency checks reject, never backfill** (`product-truth.md`).
6. **Modular monolith; explicit module boundaries; no incidental microservice split** (`module-boundaries.md`).
7. **No SKU-prefix / category / heuristic substitutes for canonical Product Truth.**

## What "do not weaken the architecture" means operationally

- A request to "just let the consultant drag the panel" is a request to break invariant 2. Reject it and cite the governing contract; offer the compliant alternative (geometry editing) instead.
- A request to "store the product's role on the BOM line so we don't have to look it up" duplicates authority (invariant 1/5). Reject; consume the owner's value through its public API.
- A request to "derive the role from the SKU prefix" breaks invariant 5/7. Reject.
- A request to "split Project into its own service" is invariant 6. Do not do it silently; escalate to governance.

When you reject, always explain **which contract governs**, **why**, and **the compliant path**.
