# Engineering decisions: provisional developer defaults (NOT APPROVED)

> **Status: provisional. Every value below REQUIRES APPROVAL.** Specification v1.4 §13 lists these items as **Open**, and §16 says development of an affected area must not start until they are closed. The values here were chosen by the developer. They are **not** business rules or approved architecture decisions.
>
> Each item's classification (already specified / engineering detail / requires architecture approval / requires business or contract approval) is in `docs/compliance/compliance-audit-v1.1.md` §7. The full register of developer assumptions (A-01 to A-27) is in §6 of the same document.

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

## Open product questions: current behaviour (REQUIRES APPROVAL)

| Question | Current behaviour (developer assumption) | Where |
|---|---|---|
| Q-17: revising a protected Actual BOM | Not allowed. A protected project is immutable, and reopening it returns 409. TPS can be regenerated. (A-08) | `ProjectService` |
| Q-15: SKU deletion | Retire (soft delete). The ID is never reused, and a database trigger blocks physical deletes. (A-07) | `SkuService`, V2 |
| Q-27h: L-corner geometry | Two independent rectangular layouts (A, B). (A-04) | `WallType` |
| G3: Canonical Parameter Dictionary | A **placeholder** CPD is shipped so the CPD-01 to CPD-09 mechanics can run. It is **not** the production parameter contract and defines no derivation formula. | `contracts/parameter-dictionary/cpd-v1.0.json` |

---

## Owner decisions (binding)

### OD-Q33: Primary SKU rules (APPROVED and CLOSED, 2026-12-04)

Decided by the owner. Closes **Q-33a**, **Q-33b** and **BR-92**. This replaces the earlier developer defaults A-16
and A-17, and removes the configurable counting basis (`wallcraft.rules.layout-primary-count-basis`).

| Rule | Decision |
|---|---|
| Primary placements per Zone | Maximum 1 |
| Every Zone at publication | Exactly 1 Primary placement; an empty Zone is not permitted in a published design |
| Distinct Primary `skuId`s per Layout | Maximum 3 |
| Same `skuId` across different Zones | Allowed |
| Same `skuId` twice in one Zone | **Rejected** |
| Different `skuId`s in one Zone | Rejected |
| Consultant project | Must preserve exactly 1 Primary placement per Zone |
| Maximum Zones per Layout | 5 |
| Primary SKU identity | `skuId` |

**Clarification (owner decision, 2026-12-04).** The Zone rule is based on Primary **placement cardinality**, not on
distinct SKU identity. Two Primary placements in one Zone are rejected even when both reference the same `skuId`.
The one-placement-per-Zone limit and the three-distinct-`skuId`-per-Layout limit are separate validations and are
reported separately.

Validation levels, as implemented:

| Level | When | Rule enforced | Code | Tests |
|---|---|---|---|---|
| A. Placement | Designer adds or changes a placement | At most one Primary placement per Zone (same `skuId` included); at most 3 distinct Primary `skuId`s per Layout; SKU must be active and permitted for the classification; position inside the Zone | `PlacementRules.check`, `DesignService.validatePlacement`, `SkuAssociationValidator` | `PlacementRulesTest` (level A), `WallcraftFlowIntegrationTest.designToProjectToTps` |
| B. Publication | Designer publishes | All of level A again, **plus every Zone holds a Primary SKU**, geometry validated, 1–5 Zones per Layout, Reference BOM valid | `PublicationPolicy.structuralBlockers`, `PlacementRules.completeness`, `DesignService.publicationBlockers` | `PlacementRulesTest` (level B), integration test (publication blocked with an empty Zone and an OPTION-only Zone, then allowed) |
| C. Project | Consultant changes a placement; Actual BOM validate/approve | Every Zone keeps exactly one Primary placement; at most 3 distinct Primary `skuId`s per Layout; position stays inside the source Zone; no Zone, Layout or placement can be created or removed by the Consultant | `ActualPlacementRules`, `ProjectService.configurePlacement`, `ProjectService.requireValid` | `ActualPlacementRulesTest`, integration test (out-of-Zone move rejected) |

BOM validation (`BomValidator`) is not the authority for Zone completeness. A BOM that does not mention every Zone
is not rejected for that reason (`BomValidatorTest.bomValidationIsNotTheAuthorityForZoneCompleteness`).

Regression tests for the clarification (all passing):

| # | Case | Expected | Test |
|---|---|---|---|
| 1 | One Primary placement in a Zone | PASS | `PlacementRulesTest.OdQ33PlacementCardinality.case1…` |
| 2 | Two placements, identical `skuId`, one Zone | FAIL | `…case2…`; integration (`designToProjectToTps`, 422) |
| 3 | Two placements, different `skuId`s, one Zone | FAIL | `…case3…`; integration (422) |
| 4 | Same `skuId` reused across two Zones | PASS | `…case4…`; integration (Z2 reuses Z1's Primary) |
| 5 | Three distinct Primary SKUs in a Layout | PASS | `…case5…` |
| 6 | Four distinct Primary SKUs in a Layout | FAIL | `…case6…` |
| 7 | Publication with an empty Primary Zone | FAIL | `…case7…`; integration (publication blocked, 422) |
| 8 | Consultant modification introducing duplicate Primary placements | FAIL | `ActualPlacementRulesTest.case8…`; integration (no project endpoint creates a placement: 404/405) |
| — | Both limits violated at once | Two separate violations | `…separateValidations_bothViolationsAreReportedIndependently` |

### OD-Q33 extension to BOM validation (APPROVED and CLOSED, 2026-12-04)

This is an extension of OD-Q33, not a new authority. It closes the outstanding Q-33 BOM interpretation. It adds no
BOM table, BOM identity, revision history or module.

> **One Zone → One Primary Placement → One Primary BOM Line.** The Primary BOM line may carry a quantity greater
> than one. Reuse of the same Primary SKU across different Zones is permitted.

| Scenario | Result |
|---|---|
| One PRIMARY BOM line in a Zone | Accept |
| Two PRIMARY BOM lines with identical `skuId` in one Zone | Reject (record the quantity on one line) |
| Two PRIMARY BOM lines with different `skuId`s in one Zone | Reject |
| Same Primary `skuId` reused across different Zones | Accept |
| One PRIMARY BOM line with quantity greater than 1 | Accept |
| More than 3 distinct Primary `skuId`s in a Layout | Reject |
| OPTION lines anchored to the owning Primary | Accept, subject to other validations |
| ADD-ON lines | Remain independent |

Responsibilities:

| Validation | Responsibility | Code |
|---|---|---|
| Primary placement cardinality | Design / Project validation | `PlacementRules`, `ActualPlacementRules` |
| Primary SKU classification | Product and BOM validation | `SkuAssociationValidator`, `BomValidator` (BR-98) |
| One PRIMARY BOM line per Zone | BOM validation | `BomValidator.checkPrimaryCounts` (counts owning PRIMARY lines) |
| PrimaryAnchorID integrity | BOM validation | `BomValidator` anchor checks |
| Three distinct Primary SKUs per Layout | Design / Project validation, and also re-checked by BOM validation (required regression case 8) | `PlacementRules`, `ActualPlacementRules`, `BomValidator` |
| OPTION anchoring | BOM validation | `BomValidator` (`ANCHOR_REQUIRED`) |
| ADD-ON independence | BOM validation | `BomValidator` (BR-96b) |
| Geometric Zone completeness | Design publication only, **never** BOM validation | `PlacementRules.completeness` |

Both the Reference BOM (Design) and the Actual BOM (Project) use this validation through the BOM Calculation
capability. The owner of each BOM decides to reject the save; BOM Calculation only reports.

Note: anchored PRIMARY-classified child lines (connectors and trims, developer assumption A-18) are not owning
Primary lines and are not counted. That modelling remains open under BR-93/BR-96a and C-12.

Regression tests (all passing):

| # | Case | Expected | Test (`BomValidatorTest.OdQ33BomLineCardinality`) |
|---|---|---|---|
| 1 | One Primary BOM line per Zone | PASS | `case1…`; plus integration |
| 2 | Duplicate Primary lines, identical SKU, one Zone | FAIL | `case2…`; integration: Reference BOM save → 422, Actual BOM save → 422 |
| 3 | Different Primary SKUs in one Zone | FAIL | `case3…` |
| 4 | Same Primary SKU across different Zones | PASS | `case4…` |
| 5 | Single Primary line with quantity > 1 | PASS | `case5…` |
| 6 | OPTION lines anchored to the Primary (owner's Z1 example) | PASS | `case6…` |
| 7 | ADD-ON lines remain independent | PASS | `case7…` |
| 8 | More than three distinct Primary SKUs per Layout | FAIL | `case8…` |

---

## Corrective actions register (Group 1, approved 2026-12-04)

Each correction restores an already-approved requirement. None adds business behaviour, modules or authorities,
changes the two-BOM model, derives BOM quantities from geometry, or closes an open engineering decision.

| ID | Correction | Requirement restored | Change | Regression tests | Status |
|---|---|---|---|---|---|
| C-01 | TPS no longer stores the Project association | DR-21, DR-16, §19.3 #4 | Migration `V6__tps_remove_duplicated_association.sql`; `TpsDocument` and `TpsDocumentReference` carry no project id or protection reference | `WallcraftFlowIntegrationTest.tpsSchemaHoldsNoProjectAssociation`; TPS response has no `configurationDesignId`/`protectionReference`; association read from `project.project_tps_document` | Done |
| C-02 | Consultant placement position must stay inside its source Zone | BR-30, BR-52 | `ActualPlacementRules.insideZone`, checked in `ProjectService.configurePlacement` | `ActualPlacementRulesTest` (inside, boundary, outside, missing polygon); integration test (move into another Zone → 422; negative coordinate → 422) | Done |
| C-03 | No proportional scaling of Zone geometry or area | BR-07, GR-82, governance rule 11 | `TpsDocumentAssembler` draws published geometry and states actual dimensions only; `renderWall` and `Wall3D` no longer rescale | `TpsDocumentAssemblerTest.zoneGeometryIsDrawnUnscaledAtPublishedDimensions`, `.noActualZoneAreaIsDerived`; integration test PDF text check; babylon-core `rendering.test.ts` | Done |
| C-04 | Invented derived formula removed | G3 / governance rule 11 | `PANEL_AREA_SQM` removed from the placeholder CPD and from `TechnicalSpecificationPolicy`/`ProductQueryService`; placeholder labelled "not the production parameter contract" | `ParameterRegistryTest.placeholderDictionaryLoadsAndDefinesNoInventedDerivedPanelArea`, plus CPD-04/05/07/08 tests | Done |
| C-05 | Owner-named OPTION sheets used | BR-94 | Dev sample data uses `ST-PVC-BASE-10` and `ST-PVC-BACK-05` as OPTION | `WallcraftFlowIntegrationTest.ownerNamedOptionSheetsExist` | Done |
| C-06 | Missing test categories added | L3 §14.2, §14.4 | See `docs/compliance/test-evidence-v1.1.md` | 32 new or extended test cases | Done (gaps listed in the audit) |
| C-07 | Repository layout aligned with G4 §3 | L3 §5.3 | Frontend `src/app`, `src/modules/{product,design,project}/…`, `src/shared/{api,components,types}`; `architecture/` test package; `application-test.yml`; `infrastructure/internal/{database,events}`; `product/internal/attributes`; `docs/{api,contracts,data-model,business-workflows}` | Frontend build and type check; `ArchitectureTest`; full suite | Done, except `internal/web` controller packages, which need architecture confirmation |
| C-08 | Docker image and compose stack verified | — | No change to `docker/Dockerfile` | Built and run in the sandbox (see `docs/compliance/compliance-audit-v1.1.md` §4.5) | Done with limits: MinIO not verified |
