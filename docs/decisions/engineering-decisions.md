# Engineering decisions: provisional developer defaults (NOT APPROVED)

> **Status: provisional. Every value below REQUIRES APPROVAL.** Specification v1.4 §13 lists these items as **Open**, and §16 says development of an affected area must not start until they are closed. The values here were chosen by the developer. They are **not** business rules or approved architecture decisions.
>
> Each item's classification (already specified / engineering detail / requires architecture approval / requires business or contract approval) is in `docs/compliance/compliance-audit-v1.0.md` §7. The full register of developer assumptions (A-01 to A-27) is in §6 of the same document.

Each default is isolated in one place, so it can be replaced when the decision is formally closed.

| ID | Decision | Provisional developer default (requires approval) | Where |
|---|---|---|---|
| ED-01 | Modulith version and empty `allowedDependencies` | Spring Modulith **1.4.14**. Verified: the annotation default is an "open" token, and an explicit `{}` means *no dependencies allowed*. `security` and `infrastructure` therefore declare `{}`. | `*/package-info.java`, `ArchitectureTest` |
| ED-02 | Precision model | Integer **micrometres** (1 mm = 1000 units), using `long` coordinates | `PrecisionModel` |
| ED-03 | Quantization | Quantized once on input: `floor(mm × 1000 + 0.5)`. No later re-snapping. Maximum coordinate ±100 m. | `PrecisionModel.quantize` |
| ED-04 | Tolerances | Exact integer predicates. Endpoints are equal after quantization. Area equality tolerance is 1 mm². | `PrecisionModel`, `DcelValidator` |
| ED-05 | Arc chord deviation | ≤ 0.5 mm | `ArcApproximation` |
| ED-06 | Arc subdivision | ≤ 10° per segment. The segment count is deterministic, and arc endpoints are kept exactly. | `ArcApproximation` |
| ED-07 | Collinear overlaps | Resolved during noding by splitting at every shared endpoint and removing duplicate atomic segments | `Noder` |
| ED-08 | Boundary crossing | Geometry outside the layout is **rejected** (no clipping) | `GeometryEngine` stage 3 |
| ED-10 | DCEL execution | Runs inside the `design` module, in memory and synchronously. Only zones (polygon, area, centroid, adjacency) and a fingerprint are persisted. | `DesignService.processGeometry` |
| ED-11 | Test datasets | Normal, boundary, degenerate, invalid and determinism cases | `GeometryEngineTest` |
| ED-12 | Face attribute | One outer boundary cycle per bounded face. Holes are rejected as disconnected components. | `Dcel` |
| ED-13 | DXF units | Read from `$INSUNITS`. If it is absent, millimetres are assumed and the UI shows a warning. The Designer can override the unit and set an origin offset. | `DxfParser`, Designer Canvas |

## Open product questions with configurable behaviour

| Question | Behaviour | Configuration |
|---|---|---|
| Q-33: what counts toward "max 3 Primary SKUs per layout" | Distinct primary SKUs (anchored child primaries are excluded) | `wallcraft.rules.layout-primary-count-basis: DISTINCT_SKU \| PRIMARY_LINES` |
| Q-17: revising a protected Actual BOM | Not allowed. A protected project is immutable, and reopening it returns 409. | — |
| Q-15: SKU deletion | Retire (soft delete). The ID is never reused, and a database trigger blocks physical deletes. | — |
| Q-27h: L-corner geometry | Two independent rectangular layouts (A, B) | `WallType` |
| G3: Canonical Parameter Dictionary | A placeholder CPD v1.0 is shipped. The registry validates the file on startup and fails fast if it is invalid. | `contracts/parameter-dictionary/cpd-v1.0.json` |
