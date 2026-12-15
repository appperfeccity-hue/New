# Product Role — Position, Ownership and Application Direction: Assessment and Correction Proposal v1.0

> **SUPERSEDED by `product-role-assessment-v1.1.md` (2026-12-04).** Kept for traceability. In particular, this
> version's treatment of G2-R10 as possibly approved ([R10-A]) is withdrawn: G2-R10 is OPEN.

| | |
|---|---|
| **Date** | 2026-12-04 |
| **Branch / baseline** | `ccr-37d4b53a-m4czd4` (assessment of the code as of commit `f0cc76d`) |
| **Requested by** | Owner brief "Product Role — Position, Ownership & Application Direction Correction" |
| **Governing records** | OD-Q33 (frozen); OD-C12 decisions 1–7; G2 amendment draft `docs/contracts/g2-amendment-primary-product-role-v1.0.md` (rev. 7) |
| **Status** | **ASSESSMENT AND PROPOSAL ONLY.** No code, test or schema has been changed. Implementation is **not authorized**. |

Governing principle (owner): **ONE PRODUCT ROLE → ONE AUTHORITATIVE OWNER → CONTROLLED APPLICATION ACROSS ALL
CONSUMER MODULES.**

---

## 0. Items the owner must resolve before this proposal can be authorized

These were found while preparing the assessment. Neither is resolved here.

### 0.1 Conflict: G2-R10 status (brief vs. recorded decision)

The brief (§8) lists **G2-R10** ("whether `SUPPORTING_PRODUCT` SKUs may have geometric placements") and **REV-3** as
**unresolved**. Its §7 and §9 also describe supporting products as placements that are merely *excluded* from
counting ("SUPPORTING_PRODUCT exclusion from placement counting").

The decision register and the amendment (rev. 7, commit `f0cc76d`) record **G2-R10 as APPROVED on 2026-12-04**:
supporting products are **not placed geometrically**, and REV-3 is accepted. That record was written from the
owner's message titled "Decide G2-R10: supporting products not placed geometrically".

| If the recorded approval stands | If the brief is correct (G2-R10 open) |
|---|---|
| Design and Project **reject** any placement whose SKU has role `SUPPORTING_PRODUCT` (levels A, B, C). F-13 is fixed by rejection. | Placement validation **excludes** supporting products from counting and completeness only. Whether they may be placed at all stays open; the register and amendment must be reverted to "G2-R10 OPEN". |

This proposal shows both variants where they differ (marked **[R10-A]** recorded approval / **[R10-B]** open). The
owner must confirm which one applies. The records are not changed until then.

### 0.2 Architecture blocker AB-01: G2-R5 immutability crosses a module boundary

G2-R5 makes a SKU's role immutable "once the SKU is referenced in a published Design", and G2-R5b rejects removal of
PRIMARY permission in the same case. Both checks run **inside the product module** (only Admin, through Product
Truth, may change the role).

The product module, however, may depend only on `infrastructure :: api` (`product/package-info.java`, L3 §9.3). It
cannot read Design data, and the brief's own direction rule (§5) forbids a reverse dependency. Publication state is
owned by the design module. **No mechanism exists today that lets Product Truth know a SKU is referenced in a
published Design.**

Possible mechanisms, listed for an architecture decision (none is chosen or implemented):

| Option | Mechanism | Architectural effect |
|---|---|---|
| AB-01-a | At publication, Design calls a product API operation that records a **role lock** for the referenced SKUs in the product schema | Adds a write operation to `ProductQueryApi`, which today is read-only (DR-10, AC-02, AC-38). The lock is product-owned, but a consumer triggers it. |
| AB-01-b | Design publishes a `DesignPublished(skuIds)` event; product listens and records the lock | The product module would depend on a design event type, i.e. a reverse dependency, unless the event type lives in a neutral module (infrastructure), which places a business event in infrastructure. |
| AB-01-c | Change the `allowedDependencies` of product to read `design :: api` | Reverses the approved dependency matrix (L3 §9.3). Creates a design ↔ product cycle. |
| AB-01-d | Admin's role change is accepted by Product, and Design rejects publication or re-validation if roles changed | Does not satisfy G2-R5 ("changes are rejected"). |

**Recommendation:** AB-01-a is the smallest change that keeps Product Truth the sole owner and adds no dependency.
It still needs explicit architecture approval because it adds a write path to the product API. Until AB-01 is
decided, G2-R5 and the locked half of G2-R5b **cannot be implemented** without breaking the approved module
boundaries.

---

## 1. Current-state architecture and data ownership assessment

| Concern | Approved position | Current state | Assessment |
|---|---|---|---|
| Business authority for Product Truth | Admin | `AccessRules`: `/api/product/**` writes are `hasRole(ADMIN)`; reads allowed to Admin, Designer, Consultant | **Correct** |
| Persistence owner | Product module, `product` schema | `product.sku`, `product.sku_permitted_classification`; `PersistenceOwnershipTest` | **Correct** for existing attributes; **no role attribute exists** |
| Product Role | Product Truth attribute, two values | **Does not exist** anywhere (code, schema, API, UI) | **Missing** (BR-93 NOT IMPLEMENTED, F-06) |
| Read-only exposure | Product API, read-only | `ProductQueryApi` (read-only) returns `ProductSpecification` | **Correct** channel; role field missing |
| Design consumption | Consumes role; counts PANEL placements | `PlacementRules` counts every `PRIMARY` placement by classification only | **Incorrect** (F-13) |
| Project consumption | Consumes role; preserves rules | `ActualPlacementRules` counts every `PRIMARY` placement | **Incorrect** (F-13) |
| BOM Calculation | Receives role as input; never infers it | `BomValidator` infers "child item" status from the **presence of a PrimaryAnchorID** | **Incorrect** (F-12): the anchor is used as a substitute for the role |
| TPS | Consumes protected Actual BOM; no role logic | `TpsDocumentAssembler` prints classification only; one sentence of installation guidance mentions "anchored connectors and trims" | **Correct**; no change needed |
| Module dependency direction | Product → Design → Project → BOM Calculation → TPS (consumption direction; no reverse dependency) | `allowedDependencies`: product → infrastructure; design → product, bomcalculation; project → product, design, bomcalculation, tps; bomcalculation, tps → infrastructure. Verified by `ApplicationModules.verify()` | **Correct**, but see AB-01 |

## 2. Product Role data model and persistence assessment

**Current model.** `product.sku` (identity, attributes, `installation_product`) plus
`product.sku_permitted_classification (sku_id, classification)` with a CHECK limiting classification to
`PRIMARY | OPTION | ADD_ON`. Entity `Sku.permittedClassifications` is an `@ElementCollection` of the enum.

**Proposed model (for approval).** Store the role on the **PRIMARY permission row**, not on the SKU row:

```sql
-- V7 (proposed, not written): Product Role (G2-R1 to G2-R4, G2-R5b)
ALTER TABLE product.sku_permitted_classification
    ADD COLUMN product_role VARCHAR(20)
        CHECK (product_role IN ('PANEL', 'SUPPORTING_PRODUCT')),
    ADD CONSTRAINT role_only_for_primary
        CHECK (classification = 'PRIMARY' OR product_role IS NULL);
```

| Requirement | How this model meets it |
|---|---|
| G2-R1 two values only | Column CHECK |
| G2-R2 / G2-R3 role applies only to PRIMARY use | Role lives on the PRIMARY permission row; CHECK forbids it on OPTION / ADD_ON rows |
| G2-R4 Product Truth owns and persists | `product` schema only; no other schema gets a column |
| G2-R5b removal before immutability clears the role | Removing the PRIMARY row removes the role with it |
| G2-R5b creation without role allowed | Column is nullable |
| G2-R5b adding PRIMARY to an existing SKU requires a role | Service rule in `SkuService.update` (a DB constraint cannot distinguish creation from a later addition) |
| No default, no inference | No `DEFAULT`; no derivation from family / category / profile / name / `installation_product` |
| G2-R5 immutability | **Blocked by AB-01** (needs a product-owned lock record and a mechanism to set it) |

Alternative (equally compliant, less direct): a nullable `product_role` column on `product.sku` plus a trigger
enforcing "null unless PRIMARY is permitted". Recommended: the permission-row model above, because applicability is
enforced declaratively.

**Not proposed:** any role column in `design.*`, `project.*` BOM or placement tables, or any role master table.

## 3. Module dependency and API direction assessment

| Interface | Current | Proposed change | Direction check |
|---|---|---|---|
| `product.api.ProductSpecification` | No role | Add nullable `ProductRole primaryRole` (enum `PANEL`, `SUPPORTING_PRODUCT`) | Product → consumers (read-only) ✔ |
| `ProductQueryApi` | Read-only | No change, **unless** AB-01-a is approved (lock operation) | AB-01 |
| `design.api` (`PublishedDesignApi`, `ReferenceBomApi`) | — | No change | ✔ |
| `bomcalculation.api.BomCalculationRequest.Line` | No role | Add transient input field `productRole` (supplied by the caller from Product Truth) | Design / Project → BOM Calculation ✔. Not persisted; BOM Calculation stores nothing (BR-99, BR-103). |
| `tps.api.TpsGenerationRequest` | Classification only | No change | ✔ |
| `allowedDependencies` | As L3 §9.3 | No change (unless AB-01-c, not recommended) | ✔ |

The BOM Calculation module keeps its own `Classification` enum and would gain its own input enum for the role (as it
already does for classification) so that it does not depend on `product :: api`.

## 4. Existing incorrect role assumptions (complete list found)

| # | Location | Incorrect assumption | Finding |
|---|---|---|---|
| IA-01 | `BomValidator.checkPrimaryCounts` | A PRIMARY line **with** an anchor is a child item and is excluded from the per-Zone and per-Layout counts | F-12 |
| IA-02 | `BomValidator.validateLine` (`ANCHOR_NOT_PRIMARY`) | An owning Primary is recognized as "PRIMARY and not anchored": anchor absence is used as identity | F-12 |
| IA-03 | `BomValidator.validateLine` | A PRIMARY line may carry an anchor; nothing rejects an anchor on a PANEL line | F-12 (G2-R7, decision 3) |
| IA-04 | `BomValidator.validateLine` | Only OPTION lines require an anchor; connector / trim lines are never required to anchor | F-06 (BR-96a, AC-35) |
| IA-05 | `BomValidator.validateLine` (`ANCHOR_SCOPE`) | Anchor scope is the same **Layout**; decision 3 requires the same **Zone** for supporting products | F-06 |
| IA-06 | `BomValidator` violation text | "a Zone allows exactly one PRIMARY line" — G2-R9 says **at most one**; the behaviour is already at-most-one, only the wording is wrong | wording |
| IA-07 | `PlacementRules.check` | Every PRIMARY placement counts toward one-per-Zone and three-per-Layout | F-13 |
| IA-08 | `PlacementRules.completeness` | Any PRIMARY placement satisfies Zone completeness, a connector included | F-13 |
| IA-09 | `ActualPlacementRules.check` | Same as IA-07 and IA-08 at level C | F-13 |
| IA-10 | `DesignerCanvas.tsx` | Every non-installation SKU, connectors and trims included, is offered as a placement; classification defaults to the SKU's first permitted class | F-13; depends on 0.1 |
| IA-11 | `BomEditor.tsx` | The anchor picker offers only "PRIMARY lines without an anchor" as owners: the UI repeats IA-02 | F-12 |
| IA-12 | `BomValidatorTest.anchoredPrimaryChildItemsDoNotCountAsOwningPrimaries` | The test **asserts the defect** (an anchored PRIMARY `CONN` line does not count) | F-12; test must be replaced |
| IA-13 | Sample data `V100` descriptions ("Connector — child item of a Primary panel") | Descriptive text only; no code reads it. No code uses `CONN` / `TRIM` category codes as roles (verified by search). | None (correct) |
| IA-14 | `VariantSelectionPolicy` (A-11) | A Consultant replacement checks family/category/profile and classification, not role. A role change through replacement is caught by level-C counting once IA-09 is fixed; the immutability question for replacement SKUs is open (A-11) | Open (A-11) |

No code was found that infers a role from category codes or from `installation_product`, or that stores role-like
data outside the product schema.

## 5. Root-cause analysis

### F-06: connectors and trims not represented as supporting products

- **Root cause:** Product Truth has no attribute distinguishing a panel from a supporting product (no role in the
  schema, entity, API or UI). Without it, BOM validation cannot know that a line must anchor, so BR-96a/AC-35 can only
  be enforced for OPTION (IA-04), and anchor scope stayed at Layout (IA-05).
- **Why it persisted:** developer assumption A-18 filled the gap with "anchored PRIMARY = child", which is now
  superseded by OD-C12.
- **Correction:** add the role (Section 2), pass it to BOM Calculation (Section 3), require anchors on
  `SUPPORTING_PRODUCT` lines and same-Zone scope.

### F-12: BOM anchor bypass

- **Root cause:** `checkPrimaryCounts` selects "owning" lines with `classification == PRIMARY && primaryAnchorRef == null`
  (IA-01). Any PRIMARY line that carries an anchor, including a second **panel**, is excluded from the one-per-Zone
  and three-per-Layout counts. IA-02 and IA-03 make it consistent internally: anchors are allowed on PRIMARY lines and
  anchor absence defines ownership.
- **Effect:** two different panels can be recorded in one Zone if the second carries an anchor. This breaks frozen
  OD-Q33 / G2-R9.
- **Correction:** count by `productRole == PANEL`, ignoring anchors; reject anchors on PANEL lines; require that an
  anchor target is a PANEL PRIMARY line. Replace the test in IA-12.

### F-13: placement counting by classification instead of role

- **Root cause:** `PlacementRules` and `ActualPlacementRules` receive only `(layout, zone, skuId, classification)`;
  no role reaches them (IA-07 to IA-09). The UI offers connectors as placements (IA-10).
- **Effect:** a connector placement counts as the Zone's Primary and blocks a real panel; a connector-only Zone passes
  completeness; connectors count toward three-per-Layout.
- **Correction:** add the role to the placement facts and count PANEL only. Then **[R10-A]** reject supporting-product
  placements outright, or **[R10-B]** only exclude them from counting and completeness.

## 6. Requirement-to-code traceability matrix

| Requirement | Current code | Status now | Planned change (after authorization) | Planned tests |
|---|---|---|---|---|
| G2-R1 two values | — | NOT IMPLEMENTED | Enum + DB CHECK (product) | PR-01, PR-02 |
| G2-R2 PRIMARY only | — | NOT IMPLEMENTED | Role on PRIMARY permission row; CHECK | PR-03 |
| G2-R3 multi-class SKU | — | NOT IMPLEMENTED | Same as G2-R2; BOM uses role only on PRIMARY lines | PR-04, BV-16 |
| G2-R4 Product Truth owns | — | NOT IMPLEMENTED | `product` schema only; read-only API field | PR-05, ARCH-01, ARCH-02 |
| G2-R5 Admin only | `AccessRules` (product writes = Admin) | Mechanism exists | Role editable only through the SKU write endpoints | PR-06 |
| G2-R5 role required before published use | — | NOT IMPLEMENTED | Design publication blocker: every PRIMARY placement / Reference BOM PRIMARY line has a role | DS-05 |
| G2-R5 immutability after publication | — | **BLOCKED (AB-01)** | Depends on AB-01 | PR-07 (after AB-01) |
| G2-R5b removal before lock clears role | — | NOT IMPLEMENTED | Permission-row model | PR-08 |
| G2-R5b removal after lock rejected | — | **BLOCKED (AB-01)** | Depends on AB-01 | PR-09 (after AB-01) |
| G2-R5b adding PRIMARY needs role | — | NOT IMPLEMENTED | `SkuService.update` rule | PR-10 |
| G2-R5b creation without role | — | NOT IMPLEMENTED | Nullable column; `SkuService.create` accepts null | PR-11 |
| No default / no inference | — | Not applicable yet | No DEFAULT; no derivation code | PR-12 (incl. CONN/TRIM SKUs with no role stay null) |
| G2-R6 placement counting PANEL only | `PlacementRules`, `ActualPlacementRules` | **FAIL (F-13)** | Role in facts; PANEL-only counting | PL-01 to PL-08 |
| G2-R6 BOM counting PANEL only | `BomValidator.checkPrimaryCounts` | **FAIL (F-12)** | Count `productRole == PANEL` | BV-01 to BV-03, BV-13, BV-14 |
| G2-R7 supporting anchors, same Zone | `BomValidator` (Layout scope, OPTION only) | **FAIL (F-06)** | Anchor required, target PANEL, same Layout + Zone | BV-04 to BV-10 |
| G2-R8 `installation_product` | `BomValidator`, `PermittedClassificationPolicy` | PASS | No change; never used for role | PR-12 |
| G2-R9 at most one PANEL line; no completeness in BOM | `BomValidator` (behaviour) | PASS for behaviour, wording IA-06; F-12 bypass | Fix wording; F-12 fix | BV-02, BV-03, BV-17 |
| G2-R10 supporting placements | — | **Status conflict (0.1)** | [R10-A] reject / [R10-B] exclude | PL-09 |
| Both BOMs identical | `ReferenceBomValidation`, `ActualBomValidation` → same `BomValidator` | PASS structurally | Both builders pass the role | BV-15, IT-03, IT-04 |
| OD-Q33 frozen | — | Unchanged | No change | All PL / BV tests |

## 7. Proposed correction plan (for authorization; nothing executed)

Order follows the dependency direction. Each step is limited to approved requirements.

| Step | Module | Change | Depends on |
|---|---|---|---|
| S-0 | docs | Owner resolves 0.1 (G2-R10) and AB-01; G2 amendment reconciled into G2 | Owner, G2 owner |
| S-1 | product | V7 migration (Section 2); `ProductRole` enum in `product.api`; `ProductSpecification.primaryRole`; `Sku` / `SkuAttributes` / commands carry the role; `SkuService` rules for G2-R5b (addition and pre-lock removal) | S-0 |
| S-2 | product | Role lock (G2-R5, locked half of G2-R5b) | AB-01 decision |
| S-3 | product (data) | Dev sample data: the 5 WPC panels `PANEL`; `ACC-CONN-C10-STD`, `ACC-TRIM-T10-BLK` `SUPPORTING_PRODUCT` (decision 6). **Production migration not written** | MIG-01, MIG-02 |
| S-4 | bomcalculation | `Line.productRole` input; `BomValidator` re-ordered per the G2 sequence: role-based counting; reject anchor on PANEL; require anchor on SUPPORTING; target PANEL, same Layout + Zone; remove IA-01 to IA-03; fix IA-06 wording | S-1 |
| S-5 | design | `ReferenceBomValidation` passes the role; `PlacementFact` carries the role; PANEL-only counting and completeness; publication blocker for missing roles; [R10-A] reject supporting placements | S-1, 0.1 |
| S-6 | project | `ActualBomValidation` passes the role; `ActualPlacementRules` PANEL-only; [R10-A] reject supporting placements. **No change to `VariantSelectionPolicy` (A-11 open)** | S-1, 0.1 |
| S-7 | frontend | SKU editor: role selector visible only when PRIMARY is permitted, no preselected value, read-only when locked (after S-2); BOM editor anchor picker offers PANEL lines; designer canvas per 0.1 | S-1, S-5 |
| S-8 | tests | Section 8 | S-1 to S-7 |
| S-9 | docs | Audit re-run; F-06, F-12, F-13 closed only on passing evidence | S-8 |

**Explicitly not in the plan:** new modules or services; role tables or columns outside `product`; SKU or design
versioning; BOM history; changes to OD-Q33; geometry-to-BOM quantities; any behaviour for MIG-01, MIG-02, A-11,
REV-2, REV-5, REV-6, REV-7, or the open questions in Section 9.

## 8. Regression test plan

Test IDs are proposed. The 15 OD-C12 tests are mapped to BV-xx.

### 8.1 Product (unit + integration with Testcontainers)

| ID | Test | Expected |
|---|---|---|
| PR-01 | Role values limited to `PANEL`, `SUPPORTING_PRODUCT` (API and DB CHECK) | Other values rejected |
| PR-02 | DB rejects a role on an OPTION / ADD_ON permission row | Constraint error |
| PR-03 | OPTION-only and ADD-ON-only SKUs expose no role | `primaryRole == null` |
| PR-04 | SKU permitted PRIMARY + OPTION exposes the role for PRIMARY use only | Role present; OPTION validation unaffected |
| PR-05 | Role persisted only in the `product` schema | `PersistenceOwnershipTest` extension: no `*role*` column in other schemas |
| PR-06 | Designer / Consultant cannot change the role | 403 |
| PR-07 | Role change after publication rejected (after AB-01) | 409 / 422 |
| PR-08 | Removing PRIMARY before lock clears the role | Role absent |
| PR-09 | Removing PRIMARY after lock rejected (after AB-01) | Rejected |
| PR-10 | Adding PRIMARY to an existing SKU without a role | Rejected |
| PR-11 | Creating a SKU with PRIMARY and no role | Accepted; role null |
| PR-12 | No default / no inference: SKU with category `CONN`, `TRIM` or `installation_product = true` created without a role stays without one | Role null |

### 8.2 BOM Calculation (`BomValidatorTest`, pure unit)

| ID | Test (OD-C12 #) | Expected |
|---|---|---|
| BV-01 | One PANEL PRIMARY per Zone (#1) | Pass |
| BV-02 | Two PANEL lines, same SKU, one Zone (#2) | `ZONE_PRIMARY_LIMIT` |
| BV-03 | Two PANEL lines, different SKUs (#3) | `ZONE_PRIMARY_LIMIT` |
| BV-04 | Connector SUPPORTING anchored to PANEL, same Zone (#4) | Pass |
| BV-05 | Trim SUPPORTING anchored to PANEL, same Zone (#5) | Pass |
| BV-06 | PANEL line carrying an anchor (#6) | Rejected |
| BV-07 | SUPPORTING line without anchor (#7) | Rejected |
| BV-08 | SUPPORTING anchored to a PANEL in another Zone / another Layout (#8) | Rejected |
| BV-09 | SUPPORTING anchored to an OPTION line (#9) | Rejected |
| BV-10 | SUPPORTING anchored to an ADD-ON line (#10) | Rejected |
| BV-11 | A supporting SKU supplied with role PANEL is treated as PANEL (#11) | Follows the supplied role |
| BV-12 | Same PANEL SKU reused across Zones (#12) | Pass |
| BV-13 | Four distinct PANEL SKUs in a Layout (#13) | `LAYOUT_PRIMARY_LIMIT` |
| BV-14 | Supporting lines do not increase either count (#14) | Pass |
| BV-15 | Reference and Actual BOM builders produce identical results for the same lines (#15) | Identical violations |
| BV-16 | **Anchor bypass prevention:** second PANEL line carrying an anchor in the same Zone | `ZONE_PRIMARY_LIMIT` **and** anchor rejection; replaces IA-12 |
| BV-17 | Zone with no PANEL line | No violation (G2-R9: BOM does not judge completeness) |
| BV-18 | SUPPORTING anchored to another SUPPORTING line | Rejected |

### 8.3 Design and Project placement

| ID | Test | Expected |
|---|---|---|
| PL-01 | One PANEL placement per Zone (A, B, C) | Pass |
| PL-02 | Second PANEL placement in a Zone, same or different SKU | Rejected |
| PL-03 | Four distinct PANEL SKUs in a Layout | Rejected |
| PL-04 | PANEL SKU reused across Zones | Pass |
| PL-05 | Zone with no PANEL placement at publication / project configuration | Blocked |
| PL-06 | Connector cannot satisfy completeness | Blocked |
| PL-07 | Connector does not count toward three-per-Layout | — (**[R10-B]** only; under [R10-A] the placement is rejected first) |
| PL-08 | A valid PANEL placement is not rejected because of a connector in the Zone | Pass ([R10-B]) / not reachable ([R10-A]) |
| PL-09 | Supporting-product placement | **[R10-A]** rejected at A, B, C / **[R10-B]** accepted, not counted |
| DS-05 | Publication blocked when a PRIMARY placement or Reference BOM PRIMARY line has no role | Blocked |

### 8.4 Architecture and end-to-end

| ID | Test | Expected |
|---|---|---|
| ARCH-01 | `ApplicationModules.verify()` unchanged; no new module | Pass |
| ARCH-02 | No class outside `product` declares or persists a role field except the transient BOM input | Pass |
| IT-01 | Admin creates a panel and a connector with roles; Designer publishes; Consultant validates | End-to-end pass |
| IT-02 | Duplicate PANEL placement / line rejected through the REST API | 422 |
| IT-03 | Reference BOM with anchor bypass rejected on save | 422 |
| IT-04 | Actual BOM with anchor bypass rejected on prepare and approve | 422 |

## 9. Unresolved decisions that block implementation

| # | Item | Blocks | Owner |
|---|---|---|---|
| B-1 | Implementation authorization | All steps | Owner |
| B-2 | G2 amendment reconciled into G2 (base G2 not supplied, Q-26) | All steps | G2 owner |
| B-3 | **G2-R10 status conflict** (Section 0.1); REV-3 status follows it | S-5, S-6, S-7, PL-07 to PL-09 | Owner |
| B-4 | **AB-01** mechanism for G2-R5 immutability and the locked half of G2-R5b | S-2, PR-07, PR-09 | Architecture approval |
| B-5 | MIG-01: existing PRIMARY SKUs without a verified role | S-3 (production data) | Owner |
| B-6 | MIG-02: existing published designs / protected BOMs with violations | S-3, and behaviour of existing records after S-4 to S-6 | Owner |
| B-7 | A-11: Consultant replacement and role immutability | Any change to `VariantSelectionPolicy` | Owner |
| B-8 | REV-2, REV-5, REV-6, REV-7 approval | REV-5 (API behaviour for missing roles) blocks the Actual-BOM handling of a PRIMARY line without a role | Owner |
| B-9 | **New question Q-ROLE-1:** must an OPTION (and an anchored ADD-ON) anchor to a **PANEL** line, or may it anchor to any PRIMARY line, a supporting product included? OD-Q33 says "OPTION anchors to its owning Primary"; OD-C12 does not define "owning Primary" for OPTION. | Anchor-target rule for OPTION / ADD-ON in S-4 | Owner |
| B-10 | **New question Q-ROLE-2:** may a **draft** design or an **Actual BOM** contain a PRIMARY placement or line whose SKU has no role? G2-R5 only requires the role before **published** use. | Save-time behaviour in S-4 to S-6 | Owner (links REV-5, MIG-01) |

Until B-1 to B-4 are resolved at minimum, no code changes are proposed for execution. F-06, F-12 and F-13 remain
**FAIL**. OD-Q33 remains frozen. The implementation is not declared compliant or production-ready.
