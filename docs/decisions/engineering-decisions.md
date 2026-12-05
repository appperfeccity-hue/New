# Engineering decisions: provisional developer defaults (NOT APPROVED)

> **Status: provisional. Every value below REQUIRES APPROVAL.** Specification v1.4 §13 lists these items as **Open**, and §16 says development of an affected area must not start until they are closed. The values here were chosen by the developer. They are **not** business rules or approved architecture decisions.
>
> Each item's classification (already specified / engineering detail / requires architecture approval / requires business or contract approval) is in `docs/compliance/compliance-audit-v1.1.md` §7. The full register of developer assumptions (A-01 to A-27) is in §6 of the same document.

Each default is isolated in one place, so it can be replaced when the decision is formally closed.

| ID | Decision | Provisional developer default (requires approval) | Where |
|---|---|---|---|
| ED-01 | Modulith version and empty `allowedDependencies` | **CLOSED by owner decision 2026-12-05 (with Q-06)**; see "Architecture governance decisions (2026-12-05)" below. Spring Modulith **1.4.14**. Verified: the annotation default is an "open" token, and an explicit `{}` means *no dependencies allowed*. `security` and `infrastructure` therefore declare `{}`. | `*/package-info.java`, `ArchitectureTest` |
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

> **Status: FROZEN (2026-12-04).** OD-Q33, its placement clarification and its BOM extension are binding. They change
> only by a new owner decision. No other rule, assumption or open item may be used to create an exception to them.

Binding summary:

| Rule | Decision |
|---|---|
| Primary placements per Zone | Maximum 1 |
| Primary BOM lines per Zone | Maximum 1 |
| Same SKU reused across Zones | Allowed |
| Primary BOM quantity | Greater than 1 permitted |
| Distinct Primary SKUs per Layout | Maximum 3 |
| OPTION | Must anchor to owning Primary |
| ADD-ON | Independent |
| Zone completeness | Design/Project validation, not BOM validation |

**Validation defect F-12 (owner classification, 2026-12-04).** The code excludes every PRIMARY line that carries a
PrimaryAnchorID from the one-per-Zone and three-per-Layout counts. A second panel line can therefore bypass OD-Q33 by
carrying an anchor. This is a **defect, not an exception**. OD-Q33 stays binding. The fix depends on OI-C12; see
`docs/decisions/oi-c12-investigation.md`.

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

## OD-C12: connector and trim representation (OWNER DECISION, 2026-12-04), resolves OI-C12

**Status:** business interpretation **DECIDED**. Implementation is **BLOCKED** until G2 incorporates the Product
Truth role attribute. **No code may change before then.** OD-Q33 stays FROZEN and is not modified by this decision.

### Decision 1: Classification (APPROVED)

Connectors and trims carry **PRIMARY** classification. They are supporting children of the Primary wall panel, not
OPTION or ADD-ON products. No fourth BOM classification is permitted.

> PRIMARY = Primary panel + supporting products (connectors / trims). Their product roles must remain
> distinguishable.

### Decision 2: Product identification (APPROVED: R1, Product Truth owns the product role)

| Product role | Meaning |
|---|---|
| `PANEL` | Primary wall panel |
| `SUPPORTING_PRODUCT` | Connector, trim or other approved supporting product |

Rules:

1. The product module is the sole authority for the role attribute.
2. BOM Calculation receives the role as input.
3. BOM Calculation must not define or store product roles.
4. Category codes such as `CONN` and `TRIM` must not establish product roles on their own.
5. `installation_product` keeps its existing meaning (BR-97).

**Precondition:** G2 must incorporate the attribute into the approved Product Truth contract before implementation.
The frozen CPD must not be used as a workaround.

### Decision 3: PrimaryAnchorID scope (APPROVED: same Zone)

| Relationship | Result |
|---|---|
| Supporting product → Primary panel in the same Zone | Accept |
| Supporting product → Primary in another Zone, same Layout | Reject |
| Supporting product → Primary in another Layout | Reject |
| Supporting product without PrimaryAnchorID | Reject |
| Primary panel carrying a PrimaryAnchorID | Reject |

This preserves the hierarchy Wall → Layout → Zone → Placement → SKU: a supporting product cannot become detached from
its owning Primary's Zone.

### Decision 4: OD-Q33 counting (APPROVED: PANEL-role PRIMARY lines only)

Supporting products are excluded from the Primary cardinality count **because of their authoritative Product Truth
role, never because they carry a PrimaryAnchorID.**

| BOM line | Classification | Product role | Counted under OD-Q33? |
|---|---|---|---|
| Wall panel | PRIMARY | PANEL | Yes |
| Connector | PRIMARY | SUPPORTING_PRODUCT | No |
| Trim | PRIMARY | SUPPORTING_PRODUCT | No |
| Lighting | OPTION | Functional product | No |
| Furniture | ADD-ON | Independent product | No |

Binding invariants:
- ~~exactly one PANEL-role PRIMARY line per Zone;~~ **corrected by G2-R9 (approved 2026-12-04): at most one
  PANEL-role PRIMARY BOM line per Zone; BOM validation does not determine Zone completeness (see below);**
- at most three distinct Primary panel `skuId`s per Layout;
- one Primary BOM line may carry a quantity greater than one;
- supporting products must reference their owning Primary;
- supporting products cannot bypass Primary validation;
- the Reference BOM and the Actual BOM follow identical validation rules.

**PrimaryAnchorID is a relationship, not proof of product identity.**

### Required validation sequence (for the implementation, once unblocked)

1. Read the authoritative Product Truth role.
2. Verify the classification against the SKU's permitted classifications.
3. Identify PANEL versus SUPPORTING_PRODUCT.
4. Count PANEL-role PRIMARY lines per Zone.
5. Count distinct Primary panel SKUs per Layout.
6. Reject anchors on PANEL-role lines.
7. Require anchors on SUPPORTING_PRODUCT lines.
8. Verify that the anchor references a PANEL-role PRIMARY line in the same Zone.
9. Validate OPTION and ADD-ON rules independently.

### Regression tests required before F-12 can close (planned, not yet written)

| # | Test | Expected |
|---|---|---|
| 1 | One panel PRIMARY per Zone | PASS |
| 2 | Two panel PRIMARY lines, same SKU | FAIL |
| 3 | Two panel PRIMARY lines, different SKUs | FAIL |
| 4 | Connector PRIMARY anchored to panel | PASS |
| 5 | Trim PRIMARY anchored to panel | PASS |
| 6 | Panel PRIMARY carrying an anchor | FAIL |
| 7 | Supporting product without anchor | FAIL |
| 8 | Supporting product anchored to another Zone | FAIL |
| 9 | Supporting product anchored to OPTION | FAIL |
| 10 | Supporting product anchored to ADD-ON | FAIL |
| 11 | Supporting product incorrectly identified as PANEL | Follows the Product Truth role |
| 12 | Same panel SKU reused across Zones | PASS |
| 13 | Four distinct panel SKUs per Layout | FAIL |
| 14 | Supporting products do not increase the Primary count | PASS |
| 15 | Reference BOM and Actual BOM enforce identical rules | PASS |

### Prohibited by this decision

The implementation must not:
- modify OD-Q33;
- add a fourth BOM classification, another BOM table or another BOM identity;
- create another business module;
- give BOM Calculation Product Truth ownership;
- treat category codes as authoritative product roles;
- change the meaning of Installation Products.

### Effect on existing records

| Item | Status |
|---|---|
| A-18 | **Superseded by OD-C12** (business interpretation decided). The current code still implements A-18 until C-12 is implemented. |
| OI-C12 | **Resolved** by OD-C12 |
| C-12 | **Blocked** on the G2 Product Truth contract update |
| F-12 | **OPEN**: implementation and the 15 regression tests are required |
| F-13 | **OPEN**: placement counts must use the PANEL role (decision 5) |
| BR-96a / AC-35 | OPEN until C-12 is implemented |

### Additional owner decisions (APPROVED 2026-12-04, confirming the three open points)

These decisions clarify business ownership and validation. **They do not authorize implementation** before the G2
Product Truth contract is updated and approved. OD-Q33 stays FROZEN and is not modified.

#### Decision 5: Placement validation counts PANEL-role SKUs only (APPROVED)

The one-Primary-placement-per-Zone rule and the maximum-three-distinct-Primary-SKUs-per-Layout rule count
**PANEL-role SKUs only**, at every placement validation level (A placement, B publication, C project configuration).

| Product role | Geometric Primary placement |
|---|---|
| `PANEL` | Counts |
| `SUPPORTING_PRODUCT` | Does not count |

A connector or trim cannot become another geometric Primary placement merely because its BOM classification is
PRIMARY. It follows that Zone completeness ("no empty Zone") is satisfied only by a PANEL-role Primary placement.

#### Decision 6: Existing SKU role assignment (APPROVED)

The role is set from the SKU's **actual product function**, never from category-code names.

| Existing SKU type | Product role |
|---|---|
| Wall panels | `PANEL` |
| `ACC-CONN-C10-STD` | `SUPPORTING_PRODUCT` |
| `ACC-TRIM-T10-BLK` | `SUPPORTING_PRODUCT` |
| Other supporting connectors / trims | `SUPPORTING_PRODUCT` |

Existing SKUs must not be classified automatically by category. The Product Truth owner must verify the remaining
existing PRIMARY SKUs before migration.

#### Decision 7: Role applicability (APPROVED: PRIMARY-class SKUs only)

| BOM classification | Product role |
|---|---|
| PRIMARY | `PANEL` or `SUPPORTING_PRODUCT` |
| OPTION | Not applicable |
| ADD-ON | Not applicable |

This preserves the three-class BOM model. The role is not extended to functional products (OPTION) or independent
furniture (ADD-ON), and no further classification is introduced.

### Consolidated governance (OD-C12, decisions 1–7)

| Owner | Responsibility |
|---|---|
| **Product Truth** | Owns SKU permitted classification. Owns the `PANEL` / `SUPPORTING_PRODUCT` role of PRIMARY-class SKUs. |
| **Design / Project** | Count PANEL-role placements. Enforce one PANEL placement per Zone and at most three distinct PANEL SKUs per Layout. |
| **BOM Calculation** | Receives classification and role from Product Truth as input. Counts PANEL-role PRIMARY lines. Validates supporting-product anchors. Does not own, store or redefine Product Truth. |
| **Reference BOM and Actual BOM** | Follow identical validation rules. |

### G2 dependency list (what the G2 Product Truth contract must incorporate before C-12 starts)

| # | G2 item | Source |
|---|---|---|
| G2-R1 | Product Truth attribute **product role** with values `PANEL` and `SUPPORTING_PRODUCT`, owned solely by the product module | Decision 2 |
| G2-R2 | Applicability: the role is **required** for SKUs permitted to carry PRIMARY and **absent** (not applicable) for SKUs permitted only OPTION or ADD-ON | Decision 7 |
| G2-R3 | Behaviour for a SKU whose permitted classifications include PRIMARY **and** another class: the role applies to its PRIMARY use only | Decision 7 (contract wording needed; not decided here) |
| G2-R4 | Exposure of the role through the product module's public API, so that Design, Project and BOM Calculation receive it as read-only input | Decisions 2, 5 |
| G2-R5 | Role governance: who may set or change it (Admin in Mini PLM, by analogy with permitted classification) and whether a change is allowed while the SKU is referenced by a published design or protected BOM | Decision 2 (contract wording needed; not decided here) |
| G2-R6 | Placement rules (BR-90, BR-91, Zone completeness) count PANEL-role placements only | Decision 5 |
| G2-R7 | BOM rules: PANEL-role PRIMARY lines counted; `SUPPORTING_PRODUCT` lines must anchor to a PANEL-role PRIMARY line in the same Zone; PANEL lines must not carry an anchor | Decisions 3, 4 |
| G2-R8 | `installation_product` keeps its meaning (BR-97) and is independent of the role | Decision 2 |

G2-R3 and G2-R5 are listed so that G2 states them; this register does not decide them. The CPD (G3) is not used for
the role.

### Existing SKU role migration requirements

The migration that introduces the role (to be written under C-12, after G2 is approved) must meet these requirements:

1. **No automatic derivation.** The role is not computed from family, category or profile codes (`CONN`, `TRIM`,
   `ACC`, `WPC`, …), from the SKU name or description, or from `installation_product`.
2. **Owner-verified mapping.** The migration uses an explicit, owner-verified list of `skuId → role`. The Product
   Truth owner verifies every existing PRIMARY-permitted SKU before the migration runs.
3. **No default value.** A PRIMARY-permitted SKU without a verified role is not silently given `PANEL` or
   `SUPPORTING_PRODUCT`. The migration fails, or the SKU is blocked from new PRIMARY use until a role is set; G2
   chooses which.
4. **Not applicable for OPTION/ADD-ON-only SKUs.** Their role stays empty.
5. **Database constraints.** A role is present exactly when the SKU is permitted PRIMARY; values are limited to
   `PANEL` and `SUPPORTING_PRODUCT`. The constraint lives in the `product` schema only.
6. **No other module stores the role.** Design, Project and BOM Calculation read it through the product API;
   BOM line tables gain no role column.
7. **Existing records re-validated.** After migration, published designs and existing Reference and Actual BOMs are
   re-validated under the new rules and any violation is reported to the owner. Whether a violation blocks existing
   records is a G2/owner decision and is not assumed here.
8. **Identity unchanged.** No SKU identity, BOM identity or BOM revision changes as a result of the migration.

Development sample data (`db/sampledata/V100__product_sample_data.sql`) holds these PRIMARY-permitted SKUs. The roles
below apply decision 6 to their actual function; they are sample data, not production data, and production SKUs still
need owner verification:

| Sample SKU | Function | Role under decision 6 |
|---|---|---|
| `WPC-FLUTED-P160-WAL`, `-OAK`, `-WHT` | Fluted wall panel | `PANEL` |
| `WPC-FLAT-P200-GRY`, `-WHT` | Flat wall panel | `PANEL` |
| `ACC-CONN-C10-STD` | Connector | `SUPPORTING_PRODUCT` |
| `ACC-TRIM-T10-BLK` | Trim | `SUPPORTING_PRODUCT` |
| `ST-PVC-BASE-10`, `ST-PVC-BACK-05`, `LIT-PLIGHT-L01-STD` | OPTION only | Not applicable |
| `FUR-SHELF-S600-WAL` | ADD-ON only | Not applicable |
| `ACC-ADH-A01-STD` | Installation Product (no class) | Not applicable |

### Finding F-13 identified while recording decision 5

The current placement rules (`PlacementRules.check`, `PlacementRules.completeness`, `ActualPlacementRules.check`)
count **every** PRIMARY placement. Because connector and trim SKUs are permitted PRIMARY, today:
- a connector placement counts as the Zone's one Primary, so a panel placed afterwards is rejected;
- a Zone holding only a connector passes the "no empty Zone" check at publication and project configuration;
- connectors and trims count towards the three distinct Primary SKUs per Layout.

This contradicts decision 5. It is recorded as **F-13 (FAIL)** and, like F-12, is fixed under C-12 once G2 carries
the role. No code is changed now.

### Contract amendment draft

The G2 amendment that carries G2-R1 to G2-R8 is drafted in
`docs/contracts/g2-amendment-primary-product-role-v1.0.md` (DRAFT, awaiting owner approval). Developer review added
seven revision proposals (REV-1 to REV-7) and three open questions: **G2-R9**, **G2-R10** and **G2-R5b**.

**G2-R9 matters most.** The invariant "exactly one PANEL-role PRIMARY line per Zone" (decision 4 above, and §7.1 of
the owner draft) conflicts with the frozen OD-Q33 BOM extension. That extension says BOM validation allows at most one
PRIMARY line per Zone and is never the authority for Zone completeness. The owner resolved this on 2026-12-04 by approving
"at most one" (see G2-R9 below).

### G2-R9: BOM cardinality wording (APPROVED 2026-12-04)

**Decision: APPROVED (REV-1 / G2-R9).** The BOM rule is **at most one**, not exactly one. Approved wording:

> Each Zone may contain at most one PANEL-role PRIMARY BOM line. BOM validation must reject multiple PANEL-role
> PRIMARY BOM lines within the same Zone. Supporting products are excluded from this cardinality count based on their
> authoritative Product Truth role.
>
> BOM validation does not determine Zone completeness. Whether every Zone contains a Primary placement is governed
> exclusively by Design and Project validation.

1. During BOM validation a Zone may have zero or one PANEL-role PRIMARY BOM line.
2. Two PANEL-role PRIMARY BOM lines in the same Zone are rejected.
3. Supporting-product lines are excluded from Primary cardinality counting by their Product Truth role.
4. A single Primary BOM line may carry a quantity greater than one.
5. BOM validation does not determine whether every Zone has a Primary.
6. Zone completeness remains the responsibility of Design and Project validation.

This preserves frozen OD-Q33 and corrects the "exactly one" invariant in decision 4. No implementation authorization
is granted.

### G2-R1 to G2-R8 (APPROVED 2026-12-04, except G2-R5)

| ID | Approved position |
|---|---|
| G2-R1 | Only two role values: `PANEL` and `SUPPORTING_PRODUCT` |
| G2-R2 | The role applies only to PRIMARY-class use |
| G2-R3 | A SKU permitted under several classifications has a role for its PRIMARY use only |
| G2-R4 | Product Truth exclusively owns and persists the role |
| G2-R6 | Placement and BOM cardinality count PANEL-role SKUs / lines only |
| G2-R7 | A supporting product anchors to its owning PANEL-role Primary in the same Zone |
| G2-R8 | `installation_product` keeps its existing meaning |

G2-R5 was decided separately (below).

### G2-R5: Product Role authority and immutability (APPROVED 2026-12-04)

1. **Authority.** Admin is the only role authorized to assign or change a SKU's Product Role. No Designer, Consultant
   or other module may modify it.
2. **Initial assignment.** Admin must assign the role before the SKU is used in a published Design. It is not
   required at SKU creation.
3. **Immutability trigger.** Once a SKU is referenced in a published Design, its role becomes immutable.
4. **After publication.** Role changes are rejected. No post-publication override or exception workflow is authorized.
5. **Ownership.** Product Truth remains the sole authority and persistence owner of the role.

Scope: G2-R5 only. G2-R5b (role when a SKU gains or loses PRIMARY permission), G2-R10, MIG-01, MIG-02 and REV-2 to
REV-7 remain OPEN. This is an owner decision, not implementation authorization.

**Observation (not decided).** Under assumption A-11 (`VariantSelectionPolicy`, REQUIRES APPROVAL) a Consultant may
replace a placed SKU with another ACTIVE variant. That SKU can enter a project, a protected Actual BOM or a TPS without
being referenced in any published Design. G2-R5 does not say whether its role is then mutable, or must be assigned
before that first project use. Left for the owner; the trigger is not extended by assumption.

### G2-R5b: role when permitted classifications change (APPROVED 2026-12-04)

The owner's first wording ("role cleared when PRIMARY permission is removed") would have modified a role that G2-R5
makes immutable. The owner resolved that interaction, decided the addition case, and then corrected the
interpretation so that creating a SKU with PRIMARY is not treated as adding PRIMARY (which would have contradicted
G2-R5 point 2). The corrected interpretation below supersedes the earlier record.

**Corrected interpretation (owner, 2026-12-04).** Product Role is governed by Admin and applies only to a SKU's
PRIMARY-class use.

1. **Removing PRIMARY before immutability.** If the SKU has not been referenced in a published Design, Admin may
   remove PRIMARY permission. The Product Role must be cleared.
2. **Removing PRIMARY after immutability.** If the role is locked under G2-R5 because the SKU has been referenced in a
   published Design, removal of PRIMARY permission is rejected. No override workflow is permitted.
3. **Adding PRIMARY to an existing SKU.** Admin must assign `PANEL` or `SUPPORTING_PRODUCT` in the same change.
   PRIMARY permission cannot be added without an explicit role assignment.
4. **Creating a new SKU with PRIMARY permission.** SKU creation is **not** a subsequent addition of PRIMARY
   permission. The role may be assigned at creation or later by Admin, but must be assigned before the SKU is used in
   a published Design (consistent with G2-R5 point 2).
5. **No default role.** The system must never infer or automatically assign a role from category, product family,
   profile, SKU name or other product attributes.
6. **Role authority.** Admin is the only role authorized to assign or change the role. Product Truth remains its sole
   authority and persistence owner.
7. **Immutability.** Once the SKU is referenced in a published Design, its role cannot be changed.

This is a new restriction on Product Truth maintenance: today Admin may change a SKU's permitted classifications
freely, including on SKUs already in use.

**Boundary.** This decision does not resolve Consultant SKU replacement under A-11 (see the G2-R5 observation). That
case remains open and is not approved by this decision.

**Observation (not decided).** Point 3 governs new grants of PRIMARY to existing SKUs. SKUs that already carry PRIMARY
when the role is introduced are governed by the migration rules (MIG-01), which remain open.

Scope: G2-R5b only. G2-R10, MIG-01, MIG-02 and REV-2, REV-3, REV-5, REV-6, REV-7 remain OPEN. Not implementation
authorization.

### G2-R10: geometric placement of supporting products (OPEN)

**Status: OPEN.** There is no approved decision authorizing or prohibiting geometric placement of
`SUPPORTING_PRODUCT` SKUs. Unresolved:

- Can connectors and trims (`SUPPORTING_PRODUCT` SKUs) have geometric placements?
- If permitted, must a PANEL-role Primary placement exist in the same Zone?
- How do supporting-product placements interact with Zone completeness?

Until an explicit owner decision is recorded, neither placement behaviour is authorized.

> *Correction record (2026-12-04).* An earlier entry in this register (commit `f0cc76d`) recorded G2-R10 as
> **APPROVED** ("supporting products are not placed geometrically"). It was written from the title of an owner message
> that contained no decision text. The owner has confirmed that no approval was given. The entry is **withdrawn**, and
> so are its stated consequences: decision 5's table is not refined, F-13 is not redefined as "reject supporting
> placements", and supporting-product placements are not a migration-report item.

### Product Role assessment (v1.1, 2026-12-04)

`docs/compliance/product-role-assessment-v1.1.md` (supersedes v1.0) classifies every item as an approved business
rule, an approved architecture rule, a proposed architecture change, an unresolved owner decision, an implementation
defect, or implementation authorization.

- **G2-R10 is OPEN** (see above). Neither rejecting nor accepting supporting-product placements is authorized.
- **AB-01** is an enforcement gap for the approved G2-R5 / G2-R5b rules, not an open business question. The proposed
  mechanism is in `docs/decisions/adr-ab-01-product-role-lock.md`. Its status is **PROPOSED**; it is **not approved**.
- **Q-ROLE-1** (OPTION / ADD-ON anchor target) and **Q-ROLE-2** (role-less PRIMARY use before publication) are OPEN.
  Q-ROLE-1 blocks part of the F-12 correction (S-4b), because any change to the anchor-target rule answers it by
  implication.
- No implementation authorization.

### Status after the additional decisions

| Item | Status |
|---|---|
| OD-Q33 | FROZEN |
| OD-C12 decisions 1–4 | APPROVED |
| Decision 5: placement role interpretation | APPROVED |
| Decision 6: existing SKU role assignment | APPROVED |
| Decision 7: role applicability | APPROVED |
| G2 Product Truth contract update (G2-R1 to G2-R8) | DRAFTED (`docs/contracts/g2-amendment-primary-product-role-v1.0.md`). **G2-R1 to G2-R8 APPROVED** 2026-12-04 (G2-R5 decided separately); not yet reconciled into G2 |
| G2-R9 (BOM at most one; completeness stays with Design/Project) | **APPROVED** 2026-12-04 |
| G2-R5 | **APPROVED** 2026-12-04: Admin only; immutable once referenced in a published Design |
| G2-R5b | **APPROVED** 2026-12-04 (corrected): PRIMARY removal clears the role if not locked, rejected if locked; adding PRIMARY to an existing SKU requires a role in the same change; SKU creation with PRIMARY does not, but the role is required before first published-Design use |
| G2-R10 | **OPEN** (approval record of `f0cc76d` withdrawn) |
| AB-01 enforcement mechanism (ADR) | **PROPOSED**, awaiting architecture approval |
| Q-ROLE-1, Q-ROLE-2 | OPEN |
| MIG-01, MIG-02 | OPEN |
| A-11 Consultant replacement interaction | OPEN |
| REV-2 to REV-7 | No approval granted |
| C-12 implementation (BOM and placement) | BLOCKED on G2 |
| F-12 | OPEN (FAIL) until implementation and regression tests are complete |
| F-13 | OPEN (FAIL), new |
| 15 BOM regression tests | PENDING; placement tests for decision 5 to be added under C-12 |

---

## Open issue OI-C12 (RESOLVED by OD-C12; record kept for traceability)

**Status: RESOLVED by OD-C12 (2026-12-04).** The text below records the situation before the decision.

### Governing text (L3 v1.4)

- **BR-93 (PRIMARY):** "Primary wall-panel product. Connectors and trims are associated **child BOM items** of the
  Primary (a BOM relationship, not a geometric one)."
- **BR-96 / BR-96a:** PrimaryAnchorID links a BOM line to its owning Primary. It applies to "relevant connectors, trims
  and optional (OPTION) products."
- **BR-96b:** an independent ADD-ON line must not be forced to carry a PrimaryAnchorID.
- **AC-35:** a connector, trim or OPTION line carries the PrimaryAnchorID of its owning Primary.
- **Glossary:** "PRIMARY: BOM classification for the primary wall-panel product; connectors and trims are its
  associated child BOM items."
- **OD-Q33 (owner, binding):** one PRIMARY BOM line per Zone.

The sources say connectors and trims are **children of** the Primary. They do not say **which classification** a
connector or trim line carries, or whether such a line counts as a "PRIMARY BOM line" under OD-Q33.

### Current implementation (developer assumption A-18, as built)

| Aspect | Current behaviour | Where |
|---|---|---|
| Classification of connector/trim SKUs | Sample SKUs `ACC-CONN-C10-STD` and `ACC-TRIM-T10-BLK` are permitted **PRIMARY** | `V100__product_sample_data.sql` |
| Owning Primary vs child | A PRIMARY line **without** a PrimaryAnchorID is an owning Primary. A PRIMARY line **with** one is treated as a child. | `BomValidator.checkPrimaryCounts` |
| OD-Q33 counts | Anchored PRIMARY lines are **excluded** from the one-per-Zone and three-distinct-per-Layout counts | `BomValidator.checkPrimaryCounts` |
| Anchor target | Must be an owning (unanchored) PRIMARY line in the same BOM | `BomValidator` (`ANCHOR_*`) |
| Identifying a connector or trim | **Not possible.** Product Truth has no attribute that marks a SKU as a connector or trim. | — (Q-13 / G2) |
| BR-96a enforcement for connectors/trims | Not enforced: an unanchored connector/trim line is accepted as an owning Primary (F-06) | — |
| Regression test fixing this behaviour | `BomValidatorTest.anchoredPrimaryChildItemsDoNotCountAsOwningPrimaries`. It is kept unchanged and is **not** evidence of an approved rule. | test |

### Consequence that must be decided, not hidden

Because the validator cannot tell a connector or trim from a panel, **any** PRIMARY line can avoid the OD-Q33
one-per-Zone count by carrying a PrimaryAnchorID. For example, a second panel line `PANEL-B` anchored to `PANEL-A` in
the same Zone is accepted today. The owner has classified this as **validation defect F-12**, not an exception to
OD-Q33. It is recorded here and in the audit so that it is not silent. **It is not corrected yet, by instruction:
the fix depends on OI-C12.**

Principle (owner): **an anchor alone must never establish that a BOM line is a legitimate connector or trim.**

The investigation is in `docs/decisions/oi-c12-investigation.md`. It covers identification, classification,
distinction, anchor scope and independent verification.

### Questions for the owner (C-12)

1. **Classification.** Which classification does a connector or trim BOM line carry: PRIMARY (as a child), or
   something else? A new class would conflict with BR-97 and the three-class model, so the sources point to PRIMARY.
2. **Counting under OD-Q33.** If connector/trim lines are PRIMARY, does "one PRIMARY BOM line per Zone" count only the
   owning panel line, or all PRIMARY lines?
3. **Identification.** How does Product Truth mark a SKU as a connector or trim, so validation can tell it from a
   panel? Examples: a Product Truth attribute defined in G2/Q-13, a category, or a rule in G3. Without this, neither
   BR-96a nor a safe OD-Q33 exemption can be enforced.
4. **Anchoring.** Must every connector/trim line carry a PrimaryAnchorID (AC-35), and must it anchor to the owning
   Primary **in the same Zone**?

Until these are answered: OD-Q33 stays as decided; A-18, BR-96a, AC-35 and C-12 stay OPEN; the two-BOM architecture
is unchanged.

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

---

## Remediation Phase 2 owner decisions (2026-12-05)

Owner instruction: "Authorize R-01 scope [b] with concurrency test; C-09 option S-A".

| ID | Decision | Implemented | Not decided by this instruction |
|---|---|---|---|
| R-01 | **AUTHORIZED.** Project-row locking (CC-1) for every lifecycle transition and every edit during preparation (scope [b]), with a concurrency regression test | `ef3ff0b` | CC-3 DB trigger; optimistic version / If-Match (R-01-LU); the same treatment for design edits vs. publication (R-01-DESIGN) |
| C-09 / TR-30 | **APPROVED: option S-A.** A project and its TPS documents are accessible only to the Consultant who created it (`created_by`). Others receive 404 | `b56cf6f` (N-01) | Admin read access (ADMIN-READ); reassignment when a creator leaves (S-A-REASSIGN, option S-C) |

Records and evidence: `docs/audit/2026-12-05-remediation/10-phase2-r01-n01-remediation.md`.

This register records **only** these two decisions. A-08 (protected = immutable; TPS regeneration) is **not**
recorded as approved: R-01 enforces the existing behaviour without deciding A-08. All other items in report 08
remain OPEN.

---

## Architecture governance decisions (2026-12-05)

Owner instruction: "Close ED-01 and Q-06 on the verified evidence".

| ID | Decision | Evidence | Not decided by this instruction |
|---|---|---|---|
| ED-01 / Q-06 | **CLOSED.** The selected Spring Modulith version is 1.4.14. In this version, an omitted `allowedDependencies` is unrestricted (default "open" token), an explicit `{}` permits no dependency, and the `"module :: api"` form is enforced. Every module therefore declares its dependencies explicitly, as in G4 v1.0 — Documentation Corrigendum C1 §12.1. | `ApplicationModule.allowedDependencies` default inspected with `javap` in `spring-modulith-api-1.4.14.jar`. Phase 5 negative probe, run in a scratch copy only: undeclared `bomcalculation → product :: api` and `tps → design :: api` were rejected by `ArchitectureTest.verifiesModuleStructure`. Architecture tests on HEAD: 17 passed, 0 failed. | Re-verification if the Spring Modulith version changes, as G4 §12.1 requires; AR-05; AR-06 |

L3 v1.4 is not held in this repository. Its §12.17 and §16.2 still list ED-01 / Q-06 as open until the owner's document process records this closure there. This register records **only** this decision.

---

## Remediation Phase 4 owner decisions (2026-12-05)

Owner instruction: "Accept DP-1 with the two test gaps as documented limitations".

| ID | Decision | Implemented | Not decided by this instruction |
|---|---|---|---|
| P4-1A / DP-1 | **ACCEPTED with documented limitations.** Design-row locking (`SELECT … FOR UPDATE`) for every design edit and for publish, unpublish and delete. Limitations: L-1, the SKU-replacement edit-first test does not discriminate pre-fix from fixed code; L-2, there is no deterministic rename edit-first test. Neither ordering is regression-protected. | `4e3f9f7` | P4-1B push (NOT AUTHORIZED at the time of this entry; see follow-up below); closing L-1 / L-2; RC-4 (P4-2); RC-4 data (P4-3); lock-wait timeout (P4-4); DP-SNAP; DP-DATA |

Records and evidence: `docs/audit/2026-12-05-remediation/11-phase4-dp1-design-publication-locking.md` §5 and §10.
This register records **only** this decision.

---

## Remediation Phase 4 follow-up (2026-12-05)

| ID | Record | Implemented | Not decided by these instructions |
|---|---|---|---|
| P4-1B | **AUTHORIZED and done.** Owner instruction: "Authorize push of all seven commits". `4e3f9f7`…`ab53b92` pushed. | — | — |
| P4-2 | **ACCEPTED with documented limitations.** Owner instruction: "Authorize RC-4 correction with regression tests"; acceptance by owner decision 2026-12-05 (option B). `clearAutomatically` removed from the three bulk BOM-line deletes; 5 regression tests. Committed (R-1) and pushed (R-2). Limitations: RL-1, the `updated_at` assertions could fail spuriously within one timestamp tick; RL-2, stale-entity safety rests on code reading at `0cf72d0`, with no guard test. | `0cf72d0` | Closing RL-1 / RL-2; P4-3 (existing RC-4b/RC-4c rows); P4-4; DP-SNAP; DP-DATA; L-1 / L-2 |

Records and evidence: `docs/audit/2026-12-05-remediation/11-phase4-dp1-design-publication-locking.md` §8.1 and §10.
This register records **only** these items.
