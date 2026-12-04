# Product Role — Position, Ownership and Application Direction: Assessment and Correction Proposal v1.1

| | |
|---|---|
| **Date** | 2026-12-04 |
| **Supersedes** | `product-role-assessment-v1.0.md` |
| **Baseline** | Code on branch `ccr-37d4b53a-m4czd4` (unchanged since the v1.0 assessment) |
| **Status** | **ASSESSMENT AND PROPOSAL ONLY.** No code, schema, migration or test has been changed. Implementation is **not authorized**. |
| **Separate approval document** | AB-01 architecture decision: `docs/decisions/adr-ab-01-product-role-lock.md` (PROPOSED) |

Governing principle (owner): **ONE PRODUCT ROLE → ONE PRODUCT TRUTH OWNER → CONTROLLED CONSUMPTION BY DEPENDENT
MODULES.**

### Corrections from v1.0 (owner direction, 2026-12-04)

| v1.0 position | v1.1 correction |
|---|---|
| Treated G2-R10 as a status conflict, with two variants ([R10-A] reject / [R10-B] exclude) | **G2-R10 is OPEN.** The earlier register entry recording it as approved is withdrawn. **Neither** placement behaviour is authorized; both variants are removed from the plan. |
| AB-01 described as a blocker, with options | AB-01 is an **implementation and architecture enforcement gap** for an **approved** business rule (G2-R5, G2-R5b). The proposed mechanism is presented separately as an ADR for approval. It is **not** approved. |
| Q-ROLE-1, Q-ROLE-2 raised | Unchanged: both **OPEN**. No rule is introduced for either. |
| Single list of statuses | Every item is now classified into one of six categories (Section 1). |

---

## 1. Status classification

### 1.1 Approved business rules (owner decisions; binding)

| ID | Rule |
|---|---|
| OD-Q33 | Frozen. One Primary placement per Zone; at most 3 distinct Primary skuIds per Layout; reuse allowed; ≤ 5 Zones; no empty Zone at publication; OPTION anchors to its owning Primary; ADD-ON independent; Zone completeness belongs to Design/Project |
| OD-C12 D1 | Connectors and trims carry PRIMARY classification |
| OD-C12 D2 / G2-R4 | Product Truth (product module) is the sole authority for the role; BOM Calculation receives it as input and does not define or store it; category codes do not establish roles; `installation_product` keeps its meaning |
| OD-C12 D3 / G2-R7 | A `SUPPORTING_PRODUCT` line anchors to its owning PANEL-role Primary in the same Zone; other Zone, other Layout, no anchor → reject; a PANEL line carrying an anchor → reject |
| OD-C12 D4 / G2-R6 | Only PANEL-role PRIMARY lines count; supporting products are excluded by role, never by anchor |
| OD-C12 D5 / G2-R6 | Placement one-per-Zone and three-per-Layout count PANEL-role SKUs only; a supporting product cannot satisfy Zone Primary completeness |
| OD-C12 D6 | Existing roles by actual product function, owner-verified; never by category |
| OD-C12 D7 / G2-R2 / G2-R3 | Role applies only to PRIMARY-class use; for multi-class SKUs, to PRIMARY use only |
| G2-R1 | Two values only: `PANEL`, `SUPPORTING_PRODUCT` |
| G2-R5 | Admin only; role must exist before first use in a published Design; immutable once referenced in a published Design; changes rejected; no override |
| G2-R5b | PRIMARY removal before lock clears the role; after lock rejected; adding PRIMARY to an existing SKU needs a role in the same change; creating a SKU with PRIMARY does not; no default or inferred role |
| G2-R8 | `installation_product` keeps its meaning; never used to infer the role |
| G2-R9 | At most one PANEL-role PRIMARY BOM line per Zone; BOM validation does not determine Zone completeness |

### 1.2 Approved architecture rules (baseline; unchanged)

| Rule | Source |
|---|---|
| Seven modules with `allowedDependencies` as approved (product → infrastructure; design → product, bomcalculation, infrastructure; project → product, design, bomcalculation, tps, infrastructure; bomcalculation, tps → infrastructure) | L3 §9.3, `ArchitectureTest` |
| Authority direction Product Truth → Design → Project → BOM Calculation → TPS; no reverse dependency or circular ownership | L3, owner brief §5 |
| One PostgreSQL schema per module; no cross-schema writes | L3 §10, `PersistenceOwnershipTest` |
| `ProductQueryApi` read-only; no consumer changes Product Truth | DR-10, AC-02, AC-38 |
| Two-BOM model (Reference BOM by Designer, Actual BOM by Consultant); BOM Calculation persists nothing | BR-99, BR-103 |
| No SKU / Design versioning; no BOM history; no geometry-to-BOM quantities | L3, owner conditions |

### 1.3 Proposed architecture changes awaiting approval (NOT approved)

| ID | Proposal | Document |
|---|---|---|
| ARCH-P1 (AB-01) | New write interface `ProductRoleLockApi` in `product :: api`; synchronous lock inside the publication transaction; `product.sku_role_lock` table; ArchUnit caller restriction | `docs/decisions/adr-ab-01-product-role-lock.md` |
| ARCH-P2 | Role stored on the PRIMARY row of `product.sku_permitted_classification` (nullable, two-value CHECK, CHECK "PRIMARY rows only") | Section 3 |
| ARCH-P3 | `ProductSpecification.primaryRole` (read-only field); `BomCalculationRequest.Line.productRole` (transient input, BOM Calculation's own enum) | Section 4 |

The owner confirmed that ARCH-P2 is "directionally consistent with the approved rules". It is still a proposed
design, not an approved schema.

### 1.4 Unresolved owner decisions (OPEN; no rule may be introduced for them)

| ID | Question |
|---|---|
| G2-R10 / REV-3 | Can connectors and trims have geometric placements? If so, must a PANEL placement exist in the same Zone? How do they interact with Zone completeness? |
| Q-ROLE-1 | Must OPTION (and anchored ADD-ON) lines anchor to a PANEL-role line specifically? |
| Q-ROLE-2 | May a draft Design or an Actual BOM use, as PRIMARY, a SKU that has no role? |
| MIG-01 | Existing PRIMARY SKUs without a verified role: fail migration, or block new PRIMARY use? |
| MIG-02 | Existing published Designs / protected BOMs with violations: block or report? |
| A-11 | Consultant replacement of a placed SKU, and role immutability for SKUs that enter only through a project |
| REV-2, REV-5, REV-6, REV-7 | Amendment revisions without approval |
| ADR-Q1, ADR-Q2, ADR-Q3 | Lock scope; lock source record; locks after a design is withdrawn (Q-16) |
| G2 reconciliation | The amendment is not yet incorporated into G2 (base G2 not supplied, Q-26) |

### 1.5 Implementation defects (FAIL until corrected and verified)

| ID | Defect | Rules broken |
|---|---|---|
| F-06 | No Product Role exists; supporting products cannot be identified, so their anchors are not required and anchor scope is Layout, not Zone | OD-C12 D2, D3; BR-93, BR-96a, AC-35 |
| F-12 | BOM counting treats "has an anchor" as "is a supporting product"; an anchored second panel escapes the counts | OD-Q33, G2-R6, G2-R9 |
| F-13 | Placement counting and completeness use classification only; a supporting PRIMARY placement counts, satisfies completeness and counts toward three-per-Layout | OD-C12 D5, G2-R6 |

### 1.6 Implementation authorization

**None granted.** Required before any code, schema, migration or test change:
1. G2 amendment reconciled into G2 and approved.
2. ARCH-P1 (ADR AB-01) approved, for any step that enforces G2-R5 / the locked case of G2-R5b.
3. ARCH-P2 and ARCH-P3 approved.
4. Explicit implementation authorization from the owner.

Steps that also depend on an open decision in 1.4 stay blocked after that (Section 8).

---

## 2. Current-state architecture and data ownership

| Concern | Approved position | Current state | Category |
|---|---|---|---|
| Authority for Product Truth | Admin | `/api/product/**` writes `hasRole(ADMIN)`; reads Admin, Designer, Consultant (`AccessRules`) | Compliant |
| Persistence owner | Product module | `product.sku`, `product.sku_permitted_classification` | Compliant for existing attributes |
| Product Role | Product Truth attribute | **Absent** in schema, entity, API, UI | Defect F-06 |
| Exposure | Read-only product API | `ProductQueryApi` → `ProductSpecification` (no role) | Channel compliant; field missing |
| Design consumption | PANEL-only counting | Classification-only counting (`PlacementRules`) | Defect F-13 |
| Project consumption | PANEL-only counting | Classification-only counting (`ActualPlacementRules`) | Defect F-13 |
| BOM Calculation | Role as input; never inferred | Anchor presence used as identity (`BomValidator`) | Defect F-12 |
| TPS | Consumes protected Actual BOM | Classification printed; no role logic | Compliant |
| Immutability enforcement | Product rejects changes after publication | No mechanism; Product cannot see publication state | Enforcement gap → ARCH-P1 |
| Role inference from codes | Prohibited | None found (searched for `CONN`, `TRIM`, `installation_product` use) | Compliant |

## 3. Product Role data model and persistence (ARCH-P2, proposed)

```sql
-- Proposed, not written.
ALTER TABLE product.sku_permitted_classification
    ADD COLUMN product_role VARCHAR(20) CHECK (product_role IN ('PANEL', 'SUPPORTING_PRODUCT')),
    ADD CONSTRAINT role_only_for_primary CHECK (classification = 'PRIMARY' OR product_role IS NULL);
```

| Approved rule | How the proposed model meets it |
|---|---|
| G2-R1 | Column CHECK |
| G2-R2, G2-R3 | Role only on the PRIMARY permission row |
| G2-R4 | `product` schema only |
| G2-R5b removal before lock clears role | Deleting the PRIMARY row removes the role |
| G2-R5b removal after lock rejected | ARCH-P1 lock + trigger (not approved) |
| G2-R5b adding PRIMARY needs role | `SkuService.update` rule (the database cannot tell creation from later addition) |
| G2-R5b creation without role | Column nullable |
| G2-R5 immutability | ARCH-P1 (not approved) |
| No default / inference | No `DEFAULT`; no derivation code |

Not proposed: role columns in `design.*` or `project.*`; a role master or registry; storing the role on BOM lines.

## 4. Module dependency and API direction

| Interface | Change | Category | Direction |
|---|---|---|---|
| `ProductSpecification` | + nullable `primaryRole` | ARCH-P3 (proposed) | Product → consumers, read-only |
| `ProductQueryApi` | None | — | Stays read-only |
| `ProductRoleLockApi` | New (lock only) | ARCH-P1 (proposed) | Design → Product, in-transaction; no new module dependency |
| `BomCalculationRequest.Line` | + `productRole` (transient input) | ARCH-P3 (proposed) | Design / Project → BOM Calculation |
| `design.api`, `tps.api` | None | — | — |
| `allowedDependencies` | None | — | Unchanged |

No consumer creates, modifies, persists or infers the role.

## 5. Incorrect role assumptions found in code

| # | Location | Incorrect assumption | Defect |
|---|---|---|---|
| IA-01 | `BomValidator.checkPrimaryCounts` | Anchored PRIMARY line = supporting item; excluded from counts | F-12 |
| IA-02 | `BomValidator.validateLine` (`ANCHOR_NOT_PRIMARY`) | Owning Primary recognized by "PRIMARY and not anchored" | F-12 |
| IA-03 | `BomValidator.validateLine` | Anchors allowed on any PRIMARY line, a panel included | F-12 |
| IA-04 | `BomValidator.validateLine` | Only OPTION must anchor; supporting lines never required to | F-06 |
| IA-05 | `BomValidator.validateLine` (`ANCHOR_SCOPE`) | Anchor scope = same Layout (supporting products need same Zone) | F-06 |
| IA-06 | `BomValidator` message text | "exactly one PRIMARY line" (G2-R9: at most one); behaviour already at-most-one | Wording |
| IA-07 | `PlacementRules.check` | Every PRIMARY placement counts | F-13 |
| IA-08 | `PlacementRules.completeness` | Any PRIMARY placement satisfies completeness | F-13 |
| IA-09 | `ActualPlacementRules.check` | Same as IA-07, IA-08 at level C | F-13 |
| IA-10 | `DesignerCanvas.tsx` | Offers every non-installation SKU as a placement, connectors included | Related to F-13; **whether supporting placements are allowed is G2-R10 (open)**, so only the counting consequence is a defect |
| IA-11 | `BomEditor.tsx` anchor picker | Offers "PRIMARY lines without an anchor" as owners (repeats IA-02) | F-12 |
| IA-12 | `BomValidatorTest.anchoredPrimaryChildItemsDoNotCountAsOwningPrimaries` | Test asserts the F-12 defect | F-12 |
| IA-13 | `V100` sample-data descriptions | Text only; no code reads them | None |
| IA-14 | `VariantSelectionPolicy` | Replacement checks profile and classification, not role | Open (A-11); PANEL-only counting at level C will catch a count change |

## 6. Root-cause analysis

**F-06.** Product Truth has no role, so no consumer can tell a panel from a supporting product. BOM validation could
enforce anchors only for OPTION (IA-04) and kept Layout scope (IA-05). The gap was filled by assumption A-18
(superseded by OD-C12).

**F-12.** `checkPrimaryCounts` selects owning lines as `PRIMARY && primaryAnchorRef == null` (IA-01); IA-02 and IA-03
complete the same substitution of anchor presence for identity. A second panel with an anchor escapes OD-Q33.

**F-13.** Placement facts carry `(layout, zone, skuId, classification)` only; no role reaches the rules (IA-07 to
IA-09). The approved correction is PANEL-only counting and PANEL-only completeness. **Whether a supporting-product
placement is accepted at all is not part of the correction** (G2-R10 open): the current acceptance of such placements
is left unchanged until the owner decides.

## 7. Requirement-to-code traceability

| Requirement | Category | Current code | Status | Planned change | Blocked by | Tests |
|---|---|---|---|---|---|---|
| G2-R1 | Business, approved | — | NOT IMPL. | Enum + CHECK | ARCH-P2 | PR-01, PR-02 |
| G2-R2 / R3 | Business, approved | — | NOT IMPL. | PRIMARY-row storage | ARCH-P2 | PR-03, PR-04 |
| G2-R4 | Business, approved | — | NOT IMPL. | `product` only; read-only field | ARCH-P2, P3 | PR-05, ARCH-02 |
| G2-R5 Admin only | Business, approved | `AccessRules` | Mechanism exists | Role changed only via SKU write endpoints | ARCH-P2 | PR-06 |
| G2-R5 role before published use | Business, approved | — | NOT IMPL. | Lock refuses SKUs without role; publication blocked | ARCH-P1 | LK-02 |
| G2-R5 immutability | Business, approved | — | NOT IMPL. (enforcement gap) | Lock | **ARCH-P1** | LK-01, LK-05, LK-07, LK-09 |
| G2-R5b pre-lock removal | Business, approved | — | NOT IMPL. | PRIMARY-row deletion | ARCH-P2 | PR-08 |
| G2-R5b post-lock removal | Business, approved | — | NOT IMPL. | Lock check | **ARCH-P1** | LK-06 |
| G2-R5b add PRIMARY needs role | Business, approved | — | NOT IMPL. | `SkuService.update` | ARCH-P2 | PR-10 |
| G2-R5b create without role | Business, approved | — | NOT IMPL. | Nullable column | ARCH-P2 | PR-11 |
| No default / inference | Business, approved | none | Compliant (nothing to infer yet) | Keep | — | PR-12 |
| G2-R6 placements | Business, approved | `PlacementRules`, `ActualPlacementRules` | **FAIL (F-13)** | PANEL-only counting and completeness | ARCH-P3 | PL-01 to PL-06 |
| G2-R6 BOM | Business, approved | `BomValidator` | **FAIL (F-12)** | Count by role | ARCH-P3 | BV-01 to BV-03, BV-11 to BV-14, BV-16 |
| G2-R7 | Business, approved | `BomValidator` | **FAIL (F-06)** | Supporting anchor required; target PANEL; same Layout + Zone; PANEL anchor rejected | ARCH-P3 | BV-04 to BV-10, BV-18 |
| G2-R8 | Business, approved | unchanged | PASS | None | — | PR-12 |
| G2-R9 | Business, approved | `BomValidator` | PASS (behaviour); IA-06 wording; F-12 bypass | Wording; F-12 fix | ARCH-P3 | BV-02, BV-03, BV-17 |
| Both BOMs identical | Architecture, approved | shared `BomValidator` | PASS (structure) | Both builders pass the role | ARCH-P3 | BV-15, IT-03, IT-04 |
| G2-R10 | **Open** | current code accepts supporting placements | Not assessed as PASS or FAIL | **No change** | G2-R10 | — |
| OPTION / ADD-ON anchor target | **Open (Q-ROLE-1)** | any PRIMARY without anchor | — | See Section 8, S-4b | Q-ROLE-1 | — |
| Role-less PRIMARY use before publication | **Open (Q-ROLE-2)** | n/a | — | No rule | Q-ROLE-2 | — |

## 8. Correction plan (proposal; nothing executed)

| Step | Module | Change | Can start when |
|---|---|---|---|
| S-0 | docs | G2 reconciliation; approvals of ARCH-P1, P2, P3; implementation authorization | Owner / architecture |
| S-1 | product | ARCH-P2 schema; `ProductRole` enum; `ProductSpecification.primaryRole`; SKU commands carry the role; `SkuService` rules for G2-R5b (add needs role; pre-lock removal clears role) | S-0 (ARCH-P2, P3) |
| S-2 | product + design | ADR AB-01 lock (G2-R5 immutability; locked case of G2-R5b; role required at publication) | S-0 (ARCH-P1) and ADR-Q1 |
| S-3 | product (data) | Dev sample data roles per decision 6. Production migration **not written** | S-1; production: MIG-01, MIG-02 |
| S-4a | bomcalculation | `Line.productRole` input; count PANEL lines only; reject anchors on PANEL lines; require anchors on SUPPORTING lines with a PANEL target in the same Layout and Zone; remove IA-01 and IA-03; fix IA-06 wording | S-1 |
| S-4b | bomcalculation | Anchor-target rule for OPTION and anchored ADD-ON lines (IA-02) | **Q-ROLE-1** (see note) |
| S-4c | bomcalculation, design, project | Behaviour for a PRIMARY line or placement whose SKU has no role, before publication and in the Actual BOM | **Q-ROLE-2**, REV-5, MIG-01 |
| S-5 | design | `ReferenceBomValidation` passes the role; `PlacementFact` carries the role; PANEL-only counting and completeness. **No change to whether supporting placements are accepted** | S-1 |
| S-6 | project | `ActualBomValidation` passes the role; `ActualPlacementRules` PANEL-only. **No change to `VariantSelectionPolicy`** | S-1; A-11 for anything beyond counting |
| S-7 | frontend | SKU editor role selector (only with PRIMARY; no preselected value; read-only when locked after S-2); BOM editor anchor picker per S-4a/S-4b. **No change to placement offering** | S-1, S-4, G2-R10 for the canvas |
| S-8 | tests | Section 9 | With each step |
| S-9 | docs | Audit re-run; F-06, F-12, F-13 closed only on passing evidence | S-8 |

**Note on S-4b (why Q-ROLE-1 blocks part of the F-12 fix).** Today an OPTION line may anchor to any PRIMARY line
*without an anchor* (IA-02). After S-4a, every PANEL line is unanchored and every SUPPORTING line is anchored. So:
- keeping IA-02 unchanged would mean "OPTION anchors to PANEL only", which answers Q-ROLE-1 by implication;
- removing it would mean "OPTION may anchor to a supporting product", which also answers it.

Either choice decides Q-ROLE-1. S-4b therefore waits for the owner. S-4a can be implemented without touching the
OPTION / ADD-ON target rule, provided the owner accepts that IA-02 stays in place, unchanged, until Q-ROLE-1 is
decided.

**Explicitly excluded:** new modules or services; role or lock data outside `product`; SKU or Design versioning; BOM
history; any change to OD-Q33; geometry-to-BOM quantities; any behaviour for G2-R10, Q-ROLE-1, Q-ROLE-2, MIG-01,
MIG-02 or A-11.

## 9. Regression test plan

### 9.1 Product

| ID | Test | Expected |
|---|---|---|
| PR-01 | Only `PANEL`, `SUPPORTING_PRODUCT` accepted (API and DB) | Others rejected |
| PR-02 | DB rejects a role on OPTION / ADD_ON permission rows | Constraint error |
| PR-03 | OPTION-only and ADD-ON-only SKUs expose no role | null |
| PR-04 | PRIMARY + OPTION SKU: role applies to PRIMARY use only | Role present; OPTION validation unaffected |
| PR-05 | No role column outside `product` | `PersistenceOwnershipTest` extension |
| PR-06 | Designer / Consultant cannot change the role | 403 |
| PR-08 | PRIMARY removal before lock clears the role | null |
| PR-10 | Adding PRIMARY to an existing SKU without a role | Rejected |
| PR-11 | Creating a SKU with PRIMARY and no role | Accepted |
| PR-12 | No default / inference: `CONN`, `TRIM`, `installation_product` SKUs created without a role stay without one | null |

### 9.2 Role lock (only after ADR AB-01 approval)

LK-01 to LK-10 as listed in the ADR (publication locks; missing role blocks publication; rollback releases locks;
idempotent re-lock; post-lock role change and PRIMARY removal rejected; concurrency; ArchUnit caller rule; lock rows
immutable; module verification unchanged).

### 9.3 BOM Calculation (OD-C12 tests #1–#15 mapped)

| ID | Test (OD-C12 #) | Expected |
|---|---|---|
| BV-01 | One PANEL line per Zone (#1) | Pass |
| BV-02 | Two PANEL lines, same SKU (#2) | `ZONE_PRIMARY_LIMIT` |
| BV-03 | Two PANEL lines, different SKUs (#3) | `ZONE_PRIMARY_LIMIT` |
| BV-04 | Connector anchored to PANEL, same Zone (#4) | Pass |
| BV-05 | Trim anchored to PANEL, same Zone (#5) | Pass |
| BV-06 | PANEL line with anchor (#6) | Rejected |
| BV-07 | SUPPORTING line without anchor (#7) | Rejected |
| BV-08 | SUPPORTING anchored to another Zone / Layout (#8) | Rejected |
| BV-09 | SUPPORTING anchored to OPTION (#9) | Rejected |
| BV-10 | SUPPORTING anchored to ADD-ON (#10) | Rejected |
| BV-11 | Role supplied by Product Truth decides, not the anchor (#11) | Follows the role |
| BV-12 | PANEL SKU reused across Zones (#12) | Pass |
| BV-13 | Four distinct PANEL SKUs per Layout (#13) | `LAYOUT_PRIMARY_LIMIT` |
| BV-14 | Supporting lines do not increase counts (#14) | Pass |
| BV-15 | Reference and Actual BOM give identical results (#15) | Identical |
| BV-16 | Anchor bypass: second PANEL line with an anchor | Counted and rejected; replaces IA-12 |
| BV-17 | Zone without a PANEL line | No violation (G2-R9) |
| BV-18 | SUPPORTING anchored to another SUPPORTING line | Rejected |

OPTION / ADD-ON anchor-target tests are written only after Q-ROLE-1 is decided.

### 9.4 Placement (Design levels A, B; Project level C)

| ID | Test | Expected |
|---|---|---|
| PL-01 | One PANEL placement per Zone | Pass |
| PL-02 | Second PANEL placement, same or different SKU | Rejected |
| PL-03 | Four distinct PANEL SKUs per Layout | Rejected |
| PL-04 | PANEL SKU reused across Zones | Pass |
| PL-05 | Zone without PANEL placement at publication / project configuration | Blocked |
| PL-06 | Supporting-role fact does not satisfy completeness and does not count toward either limit (rule-level unit test on the facts) | Not counted; Zone still incomplete |

Tests on whether a supporting-product placement is **accepted or rejected** are not planned until G2-R10 is decided.

### 9.5 Architecture and end-to-end

| ID | Test |
|---|---|
| ARCH-01 | `ApplicationModules.verify()` unchanged; no new module |
| ARCH-02 | No role field declared or persisted outside `product`, except the transient BOM input |
| IT-01 | Admin creates a panel and a connector with roles; Designer publishes; Consultant validates |
| IT-02 | Duplicate PANEL placement / line rejected via REST (422) |
| IT-03 | Reference BOM anchor bypass rejected on save (422) |
| IT-04 | Actual BOM anchor bypass rejected on prepare and approve (422) |

Coverage against the owner's required list: PANEL counting (PL-01–03, BV-01–03); supporting exclusion (PL-06, BV-14);
one PANEL line max (BV-02, BV-03); same-Zone anchoring (BV-04, BV-05, BV-08); anchor-bypass prevention (BV-16,
IT-03, IT-04); three PANEL SKUs max (PL-03, BV-13); reuse (PL-04, BV-12); both BOMs (BV-15, IT-03, IT-04);
immutability (LK-01, LK-05); PRIMARY removal / addition (PR-08, PR-10, LK-06); no default / inferred role (PR-11,
PR-12); no cross-module persistence (PR-05, ARCH-02).

## 10. Blocking items

| # | Item | Category | Blocks |
|---|---|---|---|
| B-1 | Implementation authorization | Authorization | Everything |
| B-2 | G2 reconciliation | Contract | Everything |
| B-3 | ARCH-P1 (ADR AB-01), ADR-Q1 to ADR-Q3 | Architecture approval | S-2, LK tests |
| B-4 | ARCH-P2, ARCH-P3 | Architecture approval | S-1, S-4a, S-5, S-6 |
| B-5 | G2-R10 | Owner decision | Placement acceptance; designer canvas offering |
| B-6 | Q-ROLE-1 | Owner decision | S-4b |
| B-7 | Q-ROLE-2 (with REV-5, MIG-01) | Owner decision | S-4c |
| B-8 | MIG-01, MIG-02 | Owner decision | Production migration; treatment of existing records |
| B-9 | A-11 | Owner decision | Any `VariantSelectionPolicy` change; lock scope for project-only SKUs |

F-06, F-12 and F-13 remain **FAIL**. OD-Q33 remains frozen. The implementation is not declared compliant or
production-ready.
