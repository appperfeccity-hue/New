# Architecture

WallCraft OS is a **contract-driven modular monolith**. It is one Spring Boot application made of seven Spring Modulith application modules. Modules talk to each other only through their `api` named interfaces. Spring Modulith verifies the dependency graph on every build (`ArchitectureTest`).

Arrows in this diagram show software dependencies: the module at the tail calls the module at the head. Business information flows Product → Design → Project → Actual BOM → TPS. That flow does not permit a dependency.

```
                    ┌──────────────┐
                    │   project    │  Project Truth (Consultant)
                    └─┬──┬──┬──┬───┘
         ┌────────────┘  │  │  └──────────────┐
         ▼               ▼  ▼                 ▼
   ┌──────────┐   ┌────────────┐   ┌────────────────┐   ┌─────┐
   │  design  │──▶│  product   │   │ bomcalculation │   │ tps │
   └────┬─────┘   └─────┬──────┘   └───────┬────────┘   └──┬──┘
        │  ─────────────┼──────────────────┘               │
        ▼               ▼                                  ▼
   ┌──────────────────────────────────────────────────────────┐
   │ infrastructure (object storage, PDF rendering, web/obs)  │
   └──────────────────────────────────────────────────────────┘
   security — standalone (authentication, URL access matrix)
```

| Module | Owns | Allowed dependencies |
|---|---|---|
| `product` | SKU master, identity masters, the code that loads the parameter dictionary, permitted classifications | infrastructure::api |
| `design` | Design templates, layouts, DCEL geometry, zones, placements, Reference BOM, publication | product, bomcalculation, infrastructure ::api |
| `project` | Project configuration, customer wall and zone sizes, chosen colours, adaptations, Actual BOM lifecycle, TPS association | product, design, bomcalculation, tps, infrastructure ::api |
| `bomcalculation` | Stateless BOM rule validation, totals, variance | infrastructure::api |
| `tps` | TPS request validation, PDF assembly and storage | infrastructure::api |
| `security` | Users, roles, HTTP Basic, access matrix | — |
| `infrastructure` | Object storage (filesystem / S3), PDF rendering, SPA forwarding, correlation IDs | — |

The parameter dictionary (G3) is an independent contract and has not been supplied. Who owns each parameter's definition, value and storage stays open.

Each module's internal layout follows the structure specification (`api/`, `internal/<capability>/`, `internal/persistence/`, `internal/service/`, `internal/web/`).

Each module has its own PostgreSQL schema: `product`, `design`, `project`, `tps` and `security`. No foreign key crosses a schema. Cross-module references are plain identifiers, such as `skuId` and `designId`.

## Truth domains and data flow

1. **Product Truth.** Admins create SKUs. A SKU ID is `FAMILY-CATEGORY-PROFILE-VARIANT` and is never reused. Deleting a SKU retires it. Identity attributes are immutable, enforced both in the service and by a database trigger.
2. **Design Truth.** A Designer sizes each layout and uploads a DXF, then selects the dividing entities. The geometry engine builds a validated DCEL, and its bounded faces become zones (1 to 5 per layout). Placements and the Reference BOM are validated against product data and the BOM rules. Publishing freezes the design and gives it a publication reference `{designId}-P{n}`.
3. **Project Truth.** A Consultant creates a project from a published design, which snapshots its layouts, zones and placements. The Consultant then:
   - enters the customer's wall, sets zone sizes within the published limits, chooses offered colours, leaves out optional furniture and records adaptations;
   - takes the Actual BOM through `PREPARED → VALIDATED → APPROVED → PROTECTED`.
4. **TPS.** Only a protected Actual BOM may be sent to the TPS module. The module renders an immutable PDF that contains no prices, stores it, and records it against the project.

## Geometry engine (design/internal/geometry)

The pipeline is: input primitives → arc approximation → quantization → noding (intersections and collinear overlaps) → planar DCEL → face extraction → validation.

- **Number representation.** Coordinates are integer micrometres. Orientation predicates are exact. Intersections use `BigInteger` with half-up rounding, so a re-run gives byte-identical output (checked with a SHA-256 fingerprint).
- **Rejected input.** Dangling edges, disconnected components and geometry outside the layout are rejected. Nothing is clipped silently.
- **Validation checks:**
  - every half-edge cycle closes;
  - Euler's formula V − E + F = 2 holds;
  - the bounded-face areas sum to the layout area within 1 mm²;
  - each face is a simple polygon with counter-clockwise orientation.

The proposed values for ED-02 to ED-08 are listed in [../decisions/engineering-decisions.md](../decisions/engineering-decisions.md).

## Frontend

- `frontend/` is a React + TypeScript single-page app built with Vite. The backend serves it as static files. `SpaForwardingController` forwards the routes `/admin/**`, `/designer/**`, `/consultant/**` and `/login`.
- `babylon/babylon-core` (`@wallcraft/babylon-core`) is a stateless Babylon.js library: engine, camera, lighting, materials, assets, geometry and rendering. It holds no business rules.
  - Its `pure` entry point contains only polygon maths and colours, so the 2D views never load the 3D engine.
  - The 3D view is code-split and downloaded only when it is opened.

Generated module diagrams are in [modulith/](modulith/). They are regenerated by `ArchitectureTest.writesDocumentation`.

## Governing architecture document

[G4-project-structure-spring-modulith-architecture-v1.0-corrigendum-C1.md](G4-project-structure-spring-modulith-architecture-v1.0-corrigendum-C1.md) is G4, *Project Structure & Spring Modulith Architecture v1.0*. The owner approved G4 as the governing architecture reference (OD-1.4, 2026-12-02). Its detailed implementation baseline remains conditional on reconciliation with G1, G2 and G3.

This copy includes Documentation Corrigenda C1 and C2, whose corrections the owner approved on 2026-12-05:

- AR-03 (C1): explicit `allowedDependencies` declarations for all seven modules (§12.1).
- AR-04 (C1): business information flow and software dependency graph shown separately (§11.2, §21 caption).
- AR-05 (C2): `internal/web` added to the canonical package structure; three controllers documented as permitted outside it (§3, §4.2, §5.2, §6.2, §8.2).

No module, dependency, ownership or business rule changed. Version label: **G4 v1.0 — Documentation Corrigenda C1 and C2** (owner decisions, 2026-12-05).
