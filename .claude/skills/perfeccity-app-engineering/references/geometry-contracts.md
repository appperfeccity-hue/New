# Geometry Contracts

Enforce the layering: **Product Core → Design Core → Project Core.** These are three distinct geometry concerns with distinct owners. Do not create competing geometry authorities. ("Core" is only this skill's name for the three owners below.)

## The three cores

### Product Core (owner: Product Truth)
Owns **physical product properties and geometry**: dimensions, cross-sections, profiles, material/finish/colour, coverage capability, technical specs. This is the physical reality of a SKU.

### Design Core (owner: Design Truth)
**Consumes** Product Core data plus Designer inputs. Controls product compatibility, geometry constraints, placement constraints, and design integrity. Its output includes the authored Wall, Layout, Zone, and **placement geometry** of a reusable design.

### Project Core (owner: Project Truth)
Owns the **actual, customer-specific** Wall, Layout, and Zone geometry. It consumes the published Design and records the real site measurements/geometry. It does **not** re-author placement geometry (invariant 2).

## The distinction you must never collapse

- **Physical SKU dimensions** (Product Core) ≠ **design placement geometry** (Design Core) ≠ **actual customer Wall/Layout/Zone geometry** (Project Core).
- A Consultant entering the customer's wall size or zone sizes within limits (allowed) is **not** editing placement geometry (forbidden). Keep the two operations separate in API, service, and persistence (`project-truth.md`).

## When the customer's wall changes

If the customer's measured wall dimensions change, the application recalculates the project geometry only as permitted by the approved wall-to-layout rules and checks it against the selected published design. It must not move or resize Designer-authored placements. If the selected design no longer fits, Actual BOM approval remains blocked until the measurements are corrected or the Consultant selects another compatible published design. Changes to the published design itself require a new design authored by a Designer; the existing published design is not edited.

A zone taller than its panel stays blocked. No installation method for tall walls has been approved. Do not infer one from other geometry rules.

## When geometry rules are under-specified

Where behavior is not fully specified, **inspect the latest approved geometry contracts and decisions** (`docs/contracts/`, `docs/decisions/`) rather than inventing behavior. If still ambiguous, specify the question and escalate (Eval Scenario I). Do not guess a tolerance, a snapping rule, or a coordinate convention.

## Babylon relationship

Geometry *rules and ownership* live in the backend domain (the three cores). Babylon.js (`@wallcraft/babylon-core`) is the **rendering** of geometry, not a geometry authority (`babylon-engineering.md`). Validation of geometry integrity is a domain concern with tests; rendering must reflect it, not define it.
