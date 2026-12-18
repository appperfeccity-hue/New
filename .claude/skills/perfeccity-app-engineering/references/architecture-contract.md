# Architecture Contract & Approved-Source Index

This reference tells you **where the authoritative rules live** and summarizes the non-negotiable architecture. Always read the live document in the repository before acting — this file can lag; the repository is authoritative.

## Architecture style

**Contract-Driven Modular Monolith.** One backend application, one PostgreSQL database, one modular monolith with explicit Spring Modulith boundaries and contract-driven integration between modules. Microservices are **not** permitted as an independent architectural redesign; proposing one requires explicit human governance approval (see Eval Scenario F).

Root project: `wallcraft-os` (`pom.xml`, root `package.json`).

## Computational Design — Definition (ratified G6-CDEF)

Ratified at gate G6-CDEF on 2026-12-18; derived from concept package 2026-12-18 (Documents 1/4/7/9). Definition of record:

> **Computational Design** is a systematic methodology by which an authority constructs, constrains, computes and validates its own artifacts — using product geometry as input, designer-defined inputs, explicit rules, parametric relationships, geometric constraints, and deterministic computational/geometric algorithms — producing controlled, authoritative outputs, **including an explicit validity verdict as a first-class output**, **without altering which authority owns which fact**.

Ratified clauses:

- **C-α (containment).** Parametric Design is a technique contained within Computational Design. Computational Design is **not** "advanced Parametric Design."
- **C-β (validation elevated).** A validity verdict (e.g. RFC 7807 violations gating the Actual BOM lifecycle) is a **defining** output of Computational Design, not an incidental one.
- **C-γ (authority-neutral).** Computational Design operates independently inside each authority (Product, Design, Project) and **never relocates fact ownership** — it is the "Control" of the ICO overlay, not a fourth authority or a shared engine.
- **C-δ (determinism / exclusions).** Computational Design in WallCraft is deterministic and operator-driven. It does **not** require, and this definition does **not** introduce, Generative Design or AI.

This section is documentary: it defines a term and introduces no new business rule, module, geometry-ownership change, or lifecycle state.

## Technology baseline

- **Backend:** Java 21, Spring Boot 3.5.x, Spring Modulith, Maven, REST, PostgreSQL 16, Flyway, Testcontainers.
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
- `g2-amendment-primary-product-role-v1.0-rev10.md` — **binding** Primary Product Role contract (rev10 is the live revision; the older `…v1.0.md` is superseded — check status before citing).
- `g2-stage-1-addendum.md`
- `design-placement-rules-stage-3a-supplement.md`
- `bom-placement-consistency-stage-3b-supplement.md`
- `docs/contracts/README.md`

Decision records — `docs/decisions/`:
- `stage-1-product-truth-classification-decision-record.md` — the five independent product-classification attributes and the "consistency checks may reject but never fill in or change another attribute" rule.
- `stage-2-product-role-decision-record.md`
- `stage-3a-placement-rules-by-role-decision-record.md`
- `stage-3b-bom-placement-rule-a-decision-record.md`
- `stage-3c-consultant-closure-decision-record.md`
- `adr-ab-01-product-role-lock.md` — product-role lock behavior.
- `gd-3-q17-a08-product-snapshot-and-tps-regeneration-decision-record.md`
- `q-6-protection-time-revalidation-decision-record.md`
- `architecture-audit-2026-12-11-owner-decisions-ar-1-to-ar-5.md`
- `engineering-decisions.md`

Architecture — `docs/architecture/`:
- `G4-project-structure-spring-modulith-architecture-v1.0-corrigendum-C1.md` — project structure & module architecture.
- `docs/architecture/modulith/` — generated/maintained modulith documentation.

Other `docs/` areas: `api/`, `data-model/`, `business-workflows/`, `compliance/`, `audit/`, `audits/`, `remediation/`.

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
