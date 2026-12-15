# Geometry Contracts

Enforce the layering: **Product Core → Design Core → Project Core.** These are three distinct geometry concerns with distinct owners. Do not create competing geometry authorities. (The "Core" layering vocabulary follows `docs/decisions/architecture-audit-2026-12-11-owner-decisions-ar-1-to-ar-5.md`; treat it as framing for the three owners below, not a pervasive contract term.)

## The three cores

### Product Core (owner: Product Truth)
Owns **physical product properties and geometry**: dimensions, cross-sections, profiles, material/finish/colour, coverage capability, technical specs. This is the physical reality of a SKU.

### Design Core (owner: Design Truth)
**Consumes** Product Core data plus Designer inputs. Controls product compatibility, geometry constraints, placement constraints, and design integrity. Its output includes the authored Wall, Layout, Zone, and **placement geometry** of a reusable design.

### Project Core (owner: Project Truth)
Owns the **actual, customer-specific** Wall, Layout, and Zone geometry. It consumes the published Design and records the real site measurements/geometry. It does **not** re-author placement geometry (invariant 2).

## The distinction you must never collapse

- **Physical SKU dimensions** (Product Core) ≠ **design placement geometry** (Design Core) ≠ **actual customer Wall/Layout/Zone geometry** (Project Core).
- A Consultant editing actual Wall/Layout/Zone geometry (allowed) is **not** editing placement geometry (forbidden). Keep the two operations separate in API, service, and persistence (`project-truth.md`).

## When geometry rules are under-specified

Where behavior is not fully specified, **inspect the latest approved geometry contracts and decisions** (`docs/contracts/`, `docs/decisions/`, Stage-3A supplement) rather than inventing behavior. If still ambiguous, specify the question and escalate (Eval Scenario I). Do not guess a tolerance, a snapping rule, or a coordinate convention.

## Babylon relationship

Geometry *rules and ownership* live in the backend domain (the three cores). Babylon.js (`@wallcraft/babylon-core`) is the **rendering** of geometry, not a geometry authority (`babylon-engineering.md`). Validation of geometry integrity is a domain concern with tests; rendering must reflect it, not define it.
