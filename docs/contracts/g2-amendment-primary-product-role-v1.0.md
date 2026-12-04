# PERFECCITY WALLCRAFT OS

## G2 — Product Truth Contract Amendment: Primary Product Role (`PANEL` / `SUPPORTING_PRODUCT`)

| | |
|---|---|
| **Version** | 1.0 (revision 7: G2-R10 approved 2026-12-04, supporting products are not placed geometrically. Approved: G2-R1 to G2-R10, G2-R5b. Open: MIG-01, MIG-02, REV-2, REV-5, REV-6, REV-7, A-11 interaction) |
| **Status** | **DRAFT — OWNER APPROVAL REQUIRED** |
| **Contract dependency** | G2 Implementation Contract Specification v1.0, Product Truth section |
| **Related owner decisions** | OD-C12 decisions 1–7 (binding) |
| **Related frozen decision** | OD-Q33 (not modified by this amendment) |
| **Related compliance findings** | F-06, F-12, F-13 (`docs/compliance/compliance-audit-v1.1.md`) |
| **Implementation status** | **NOT AUTHORIZED.** No Product Truth, Design, Project or BOM Calculation code may change until this amendment is approved and incorporated into G2. |

> **Incorporation limit.** The base G2 v1.0 document has not been supplied to the developer (Q-26). This amendment is
> therefore written as a standalone insert. The G2 owner must choose its insertion point and reconcile its clause
> numbering and terminology with the G2 text. Nothing here replaces any G2 clause the developer has not seen.

### Revision notes (developer review of the owner draft)

The owner's draft is reproduced in Sections 1–14. Where the developer found a conflict with a recorded binding
decision, or a gap, the text is marked **[REV-n]**. Every REV is a proposal, not a decision; the owner accepts or
rejects each one in Section 13.3. No REV fills an open question with a default.

| REV | Section | Issue found | Proposed handling |
|---|---|---|---|
| REV-1 ✅ APPROVED | 7.1 | The draft requires "exactly one PANEL-role PRIMARY BOM line per Zone when the BOM is required to be complete". The frozen OD-Q33 BOM extension states that BOM validation is **at most one** PRIMARY line per Zone and is **never** the authority for Zone completeness, which belongs to Design/Project validation. "Exactly one" in a BOM rule would make BOM Calculation enforce completeness, i.e. modify OD-Q33. OD-C12 decision 4's invariant list also says "exactly one", so the same wording conflict exists in the decision register. | Proposed text keeps OD-Q33 as frozen: **at most one** PANEL-role PRIMARY line per Zone in a BOM; completeness enforced by Design/Project. Confirmation requested as **G2-R9**. |
| REV-2 | 6.4 | "Permitted replacement" refers to variant replacement, which is currently developer assumption A-11 (BR-51, REQUIRES APPROVAL). The amendment must not approve A-11 by implication. | Text clarifies that replacement rules are not defined or approved here. |
| REV-3 ✅ DECIDED | 6.1 | The draft shows supporting products placed in a Zone but does not say whether supporting products may be placed geometrically at all, or whether such a placement requires a PANEL placement in the same Zone. | Decided by the owner as **G2-R10**: not placed geometrically. |
| REV-4 | 10 | A role must also be set or cleared when a SKU's **permitted classifications** change (PRIMARY added or removed). The draft's change-control list does not cover this. | Added to G2-R5 as sub-question **G2-R5b**. Left open. |
| REV-5 | 5 | "Validation behaviour for unavailable or unverified roles" depends on the MIG-01 answer. | Cross-reference added. Left open. |
| REV-6 | 9.1 | "Five existing WPC panel sample SKUs" is not traceable. | SKU ids listed explicitly. |
| REV-7 | 12 | F-06 (BR-96a / AC-35) is corrected by the same work but is not in the acceptance criteria. | Added to criterion 11. |

---

## 1. Purpose

This amendment defines how Product Truth identifies Primary wall panels and their supporting products.

It establishes an authoritative distinction between:

- a **Primary wall panel**, which owns a Zone's primary face; and
- a **supporting product**, such as a connector or trim, which belongs to a Primary wall panel.

Both product roles retain the existing **PRIMARY** BOM classification.

The role distinction must prevent connectors and trims from being counted as independent Primary placements or
Primary BOM lines.

This amendment does not introduce another BOM classification, business authority, module or BOM identity.

## 2. Product Truth ownership

Product Truth remains exclusively owned by Admin.

The Product module is the sole authority for defining, storing, validating and exposing the Primary Product Role.
The role is a Product Truth attribute.

| Component | Responsibility |
|---|---|
| Admin / Product Truth | Owns and maintains the role |
| Product module | Stores and exposes the role |
| Designer / Design module | Consumes the role for placement and publication validation |
| Consultant / Project module | Consumes the role for project validation |
| BOM Calculation | Consumes the role for BOM validation |
| TPS | Consumes approved project/BOM results without redefining the role |

No other module may independently create or redefine this attribute.

## 3. Primary Product Role

### 3.1 Permitted values

| Value | Definition |
|---|---|
| `PANEL` | A Primary wall panel that owns the primary face of a Zone |
| `SUPPORTING_PRODUCT` | A product that supports or belongs to a Primary wall panel, including connectors and trims |

No other role values are introduced.

### 3.2 Relationship with BOM classification

The BOM classifications remain PRIMARY, OPTION and ADD-ON. The role neither replaces nor extends them.

| BOM classification | Applicable Product Role |
|---|---|
| PRIMARY | `PANEL` or `SUPPORTING_PRODUCT` |
| OPTION | Not applicable |
| ADD-ON | Not applicable |

The role applies only when a SKU is used under PRIMARY classification. OPTION and ADD-ON products do not receive it.

### 3.3 Multiple permitted classifications

Where a SKU is permitted under PRIMARY and another classification, the role applies only to its PRIMARY use. When
that SKU is used as OPTION or ADD-ON, the role must not influence classification-specific validation.

The precise contract representation of this case requires approval under **G2-R3**.

## 4. Product identity and persistence

The role is associated with the existing stable `skuId`.

1. `skuId` remains the only SKU identity.
2. The role does not generate a new SKU.
3. Changing the role does not generate a new `skuId`.
4. No SKU versioning is introduced.
5. No additional BOM identity is introduced.
6. No role column is added to Reference BOM or Actual BOM line tables.

The role is persisted exclusively in the Product schema. The database must enforce the permitted role values and the
applicability constraints.

The implementation must not derive the role from: Product Family codes; Category codes; Profile codes; Variant names;
SKU names; `installation_product`; or category naming conventions such as `CONN` or `TRIM`. These attributes keep their
existing meanings.

## 5. Product API contract

The Product module exposes the role through its existing approved Product API. Consumers receive it as read-only
Product Truth. The API must not allow the Design, Project or BOM Calculation modules to modify it.

The API contract must define:

- `skuId`;
- Primary Product Role;
- applicable classification context;
- role availability;
- validation behaviour for unavailable or unverified roles **[REV-5: depends on MIG-01]**.

Exact endpoint and DTO signatures remain subject to G2 API contract approval (Q-26). No new independent service or
module is authorized.

## 6. Placement validation contract

The role determines which PRIMARY placements count under OD-Q33.

### 6.1 One Primary placement per Zone

Only PANEL-role SKUs count as geometric Primary placements.

**Binding rule:** exactly one PANEL-role Primary placement per Zone.

Supporting products do not count as Primary placements.

**[REV-3] G2-R10: APPROVED by the owner, 2026-12-04 (binding).** Supporting products are **not placed
geometrically**. A `SUPPORTING_PRODUCT` SKU is never a Design or Project placement; it exists only as a PRIMARY BOM
line anchored to its owning PANEL-role line in the same Zone (§7.2). The second part of the original question
(whether a supporting placement needs a PANEL placement in its Zone) no longer arises.

The draft's example table is revised accordingly (the original showed connector and trim placements that "do not
count"):

| Zone | Placement attempt | Product Role | Result |
|---|---|---|---|
| Z1 | Wall panel A | `PANEL` | ACCEPT |
| Z1 | Connector A | `SUPPORTING_PRODUCT` | REJECT: not placed geometrically (G2-R10); recorded as a BOM line instead |
| Z1 | Trim A | `SUPPORTING_PRODUCT` | REJECT: not placed geometrically (G2-R10); recorded as a BOM line instead |
| Z1 | Wall panel B | `PANEL` | REJECT: second PANEL placement |
| Z2 | No PANEL placement | — | Zone incomplete; publication blocked |

Consequences that follow directly from G2-R10 (stated for traceability, not additional decisions):
- the rule applies at every placement validation level: A (placement), B (publication), C (project configuration);
- OPTION and ADD-ON placements are unaffected; the role does not apply to them (G2-R2);
- placements of supporting products that already exist in data are reported under §9.3, and their treatment follows
  MIG-02 (open).

The interaction with Consultant replacement under A-11 (a PANEL placement replaced by another variant) is not decided
here and remains open.

### 6.2 Maximum three distinct Primary SKUs per Layout

Only distinct PANEL-role `skuId` values count toward the maximum of three. Supporting products do not increase this
count. The OD-Q33 limit is unchanged.

### 6.3 Publication validation

Before publication:

1. Every Zone must contain exactly one PANEL-role Primary placement.
2. Supporting products must not satisfy Zone completeness.
3. The three-distinct-PANEL-SKU limit must pass.
4. Product classification and role must be valid.
5. Existing geometry, topology and Reference BOM validation must pass.

### 6.4 Consultant project validation

The Consultant must preserve the same rules. Site adaptation, resizing and permitted replacement must not create:

- multiple PANEL-role Primary placements in one Zone;
- a Zone without a PANEL-role Primary placement;
- more than three distinct PANEL-role Primary SKUs in one Layout.

The restriction against moving placements outside their source Zone remains binding.

**[REV-2]** This amendment does not define or approve which replacements are permitted. That remains BR-51 / developer
assumption A-11, which is still REQUIRES APPROVAL.

## 7. BOM validation contract

Both BOMs apply identical role-based validation.

| BOM | Owner |
|---|---|
| Reference BOM | Designer |
| Actual BOM | Consultant |

### 7.1 Primary BOM cardinality

Only PANEL-role PRIMARY lines count under OD-Q33.

**[REV-1 / G2-R9: APPROVED by the owner, 2026-12-04. Approved wording, binding:]**

> Each Zone may contain at most one PANEL-role PRIMARY BOM line. BOM validation must reject multiple PANEL-role
> PRIMARY BOM lines within the same Zone. Supporting products are excluded from this cardinality count based on their
> authoritative Product Truth role.
>
> BOM validation does not determine Zone completeness. Whether every Zone contains a Primary placement is governed
> exclusively by Design and Project validation.

Binding consequences:

1. During BOM validation a Zone may have zero or one PANEL-role PRIMARY BOM line.
2. Two PANEL-role PRIMARY BOM lines in the same Zone are rejected (even for the same `skuId`).
3. Supporting-product lines are excluded from Primary cardinality counting by their Product Truth role, never by
   their anchor.
4. A single Primary BOM line may carry a quantity greater than one.
5. BOM validation does not determine whether every Zone has a Primary.
6. Zone completeness remains the responsibility of Design and Project validation.

This replaces the draft wording "exactly one … when the relevant BOM is required to be complete". It preserves frozen
OD-Q33 and gives BOM validation no completeness responsibility.

### 7.2 Supporting-product validation

Every `SUPPORTING_PRODUCT` line:

1. must carry PRIMARY classification;
2. must have a PrimaryAnchorID;
3. must reference a valid PANEL-role PRIMARY line;
4. must reference its owning Primary in the same Zone;
5. must not independently satisfy Zone completeness;
6. must not increase the distinct Primary SKU count.

### 7.3 Panel validation

Every PANEL-role PRIMARY line:

1. counts toward the one-Primary-per-Zone rule;
2. counts toward the maximum-three-distinct-SKUs-per-Layout rule;
3. must not carry a PrimaryAnchorID;
4. represents the owning Primary panel.

### 7.4 OPTION and ADD-ON

Existing rules are unchanged. OPTION products keep their functional-product classification and anchoring
requirements. ADD-ON products remain independent. Installation Products keep their cross-cutting meaning and are not
a fourth BOM classification.

## 8. Validation sequence (BOM validation, mandatory)

1. Obtain authoritative Product Truth information.
2. Verify permitted BOM classification.
3. Resolve the Product Role when classification is PRIMARY.
4. Distinguish `PANEL` from `SUPPORTING_PRODUCT`.
5. Count PANEL-role PRIMARY lines per Zone.
6. Count distinct PANEL-role Primary SKUs per Layout.
7. Reject anchors on PANEL-role lines.
8. Require anchors on `SUPPORTING_PRODUCT` lines.
9. Verify that each supporting product references a PANEL-role Primary in the same Zone.
10. Validate OPTION and ADD-ON independently.

BOM Calculation must not determine product roles itself and must not use PrimaryAnchorID as evidence of product
identity.

## 9. Existing SKU migration

The migration uses an explicit, verified `skuId → role` mapping. No automatic role assignment is permitted.

### 9.1 Known sample SKU mapping (development sample data only)

**[REV-6]** SKUs listed explicitly from `backend/src/main/resources/db/sampledata/V100__product_sample_data.sql`:

| SKU | Role |
|---|---|
| `WPC-FLUTED-P160-WAL`, `WPC-FLUTED-P160-OAK`, `WPC-FLUTED-P160-WHT` | `PANEL` |
| `WPC-FLAT-P200-GRY`, `WPC-FLAT-P200-WHT` | `PANEL` |
| `ACC-CONN-C10-STD` | `SUPPORTING_PRODUCT` |
| `ACC-TRIM-T10-BLK` | `SUPPORTING_PRODUCT` |
| `ST-PVC-BASE-10`, `ST-PVC-BACK-05`, `LIT-PLIGHT-L01-STD` (OPTION), `FUR-SHELF-S600-WAL` (ADD-ON), `ACC-ADH-A01-STD` (Installation Product) | Not applicable |

Production SKU mappings require Product Truth owner verification.

### 9.2 Migration restrictions

1. No default role.
2. No role inference from category or SKU naming.
3. No change to existing SKU identities.
4. No change to BOM identities.
5. No new BOM tables.
6. No role storage in BOM line tables.
7. OPTION-only and ADD-ON-only SKUs have no role.

### 9.3 Existing designs and BOMs

After migration, existing published designs and BOMs are checked against the role rules. The migration report must
identify:

- missing role assignments;
- invalid classifications;
- duplicate PANEL-role placements;
- duplicate PANEL-role BOM lines;
- invalid supporting-product anchors;
- supporting products assigned to the wrong Zone;
- Layouts exceeding the three-distinct-PANEL-SKU limit;
- placements of `SUPPORTING_PRODUCT` SKUs (G2-R10).

The treatment of existing violations requires approval (**MIG-02**).

## 10. Security and change authority

Product Truth is the sole authority for role assignment and modification.

**G2-R5: APPROVED by the owner, 2026-12-04 (binding):**

1. **Authority.** Admin is the only role authorized to assign or change a SKU's Product Role. No Designer,
   Consultant or other module may modify it.
2. **Initial assignment.** Admin must assign the Product Role before the SKU is used in a published Design. The role
   is not required at SKU creation.
3. **Immutability trigger.** Once a SKU is referenced in a published Design, its Product Role becomes immutable.
4. **After publication.** Product Role changes are rejected. No post-publication override or exception workflow is
   authorized.
5. **Ownership.** Product Truth remains the sole authority and persistence owner of the Product Role.

**Observation recorded with G2-R5 (not decided).** The immutability trigger is the SKU's first reference in a
published Design. Under developer assumption A-11 (BR-51, REQUIRES APPROVAL), a Consultant may replace a placed SKU
with another ACTIVE variant of the same family, category and profile. Such a SKU can enter a project, a protected
Actual BOM or a TPS without ever being referenced in a published Design. G2-R5 does not state whether its role is then
mutable, or whether a role is required before that first project use. This is left to the owner; it is not resolved
here by extending the trigger.

**[REV-4] G2-R5b: APPROVED by the owner, 2026-12-04 (binding).** Role when a SKU's permitted classifications change:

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

A role change must not silently invalidate existing published or protected business records. The exact immutability
and change-control policy remains pending approval.

## 11. Explicit architectural restrictions

This amendment does not authorize:

- a fourth BOM classification;
- a separate Product Role module;
- a new BOM authority;
- a third BOM record;
- BOM history or revision tables;
- SKU versioning;
- Design versioning;
- a role column in BOM tables;
- independent role ownership in Design or Project;
- product role inference from PrimaryAnchorID;
- automatic BOM quantity calculation;
- changes to frozen OD-Q33.

## 12. Acceptance criteria

The Product Truth role implementation cannot be accepted until:

1. the two role values are defined;
2. role applicability is contractually defined;
3. Product persistence is implemented;
4. database constraints are implemented;
5. the approved Product API exposes the role read-only;
6. existing SKU mappings are verified;
7. migration behaviour is approved;
8. role-change permissions and restrictions are approved;
9. existing designs and BOMs are assessed;
10. Design, Project and BOM consumers use the same authoritative role;
11. F-06, F-12 and F-13 are corrected **[REV-7: F-06 added]**;
12. the required regression tests pass: the 15 BOM tests listed under OD-C12 and placement tests covering decision 5
    (levels A, B and C).

## 13. Approval register

### 13.1 Contract questions

| ID | Approval question | Proposed position | Owner decision |
|---|---|---|---|
| G2-R1 | Are `PANEL` and `SUPPORTING_PRODUCT` the only role values? | APPROVE | **APPROVED 2026-12-04**: Only `PANEL` and `SUPPORTING_PRODUCT`. |
| G2-R2 | Does the role apply only to PRIMARY classification? | APPROVE | **APPROVED 2026-12-04**: The role applies only to PRIMARY-class use. |
| G2-R3 | If a SKU is permitted under PRIMARY and another classification, does the role apply only to its PRIMARY use? | APPROVE | **APPROVED 2026-12-04**: The role applies only to the SKU's PRIMARY use. |
| G2-R4 | Does Product Truth exclusively own and persist the role? | APPROVE | **APPROVED 2026-12-04**: Product Truth exclusively owns and persists the role. |
| G2-R5 | Who can assign or change the role, and when is it immutable? | **OWNER DECISION REQUIRED** | **APPROVED 2026-12-04**: Admin only; role assigned before first use in a published Design; immutable once referenced in a published Design; later changes rejected, no override (§10) |
| G2-R5b | What happens to the role when a SKU's permitted classifications gain or lose PRIMARY? [REV-4] | **OWNER DECISION REQUIRED** | **APPROVED 2026-12-04, corrected interpretation**: removal clears the role if not locked, rejected if locked by G2-R5; adding PRIMARY to an existing SKU requires a role in the same change; creating a SKU with PRIMARY does not, but the role is required before first published-Design use (§10) |
| G2-R6 | Do placement and BOM counting use PANEL-role SKUs only? | APPROVE | **APPROVED 2026-12-04**: Placement and BOM cardinality count PANEL-role SKUs / lines only. |
| G2-R7 | Must supporting products reference their Primary in the same Zone? | APPROVE | **APPROVED 2026-12-04**: A supporting product anchors to its owning PANEL-role Primary in the same Zone. |
| G2-R8 | Does `installation_product` keep its existing meaning? | APPROVE | **APPROVED 2026-12-04**: `installation_product` keeps its existing meaning. |
| G2-R9 | BOM rule is **at most one** PANEL-role PRIMARY line per Zone; Zone completeness stays with Design/Project, as frozen in OD-Q33 [REV-1] | APPROVE (keeps OD-Q33 unchanged) | **APPROVED 2026-12-04** (wording in §7.1) |
| G2-R10 | May supporting products be placed geometrically, and if so must their Zone hold a PANEL placement? [REV-3] | **OWNER DECISION REQUIRED** | **APPROVED 2026-12-04**: supporting products are not placed geometrically; BOM lines only (§6.1) |

### 13.2 Migration questions (kept open; no default may be assumed)

| ID | Question | Owner decision |
|---|---|---|
| MIG-01 | Must migration fail if any applicable PRIMARY SKU has no verified role, or may that SKU simply be blocked from new PRIMARY use? | |
| MIG-02 | Must existing published designs and protected BOMs containing violations be blocked, or reported without blocking existing records? | |

### 13.3 Developer revisions

| REV | Accept / Reject |
|---|---|
| REV-1 (§7.1, at most one; links G2-R9) | **Accepted 2026-12-04** |
| REV-2 (§6.4, replacement rules not approved here) | |
| REV-3 (§6.1, supporting placements; links G2-R10) | **Accepted 2026-12-04** (decided as G2-R10) |
| REV-4 (§10, permitted-classification changes; links G2-R5b) | **Accepted 2026-12-04** (decided as G2-R5b) |
| REV-5 (§5, API behaviour depends on MIG-01) | |
| REV-6 (§9.1, explicit sample SKU ids) | |
| REV-7 (§12, F-06 added) | |

## 14. Approval statement

Approval of this amendment establishes the Product Truth role contract for implementation. It does not establish
overall G2 completion and does not authorize implementation of unresolved provisions (MIG-01, MIG-02, the A-11
interaction).

**Approval progress (2026-12-04):**

| Item | Status |
|---|---|
| G2-R1, G2-R2, G2-R3, G2-R4, G2-R6, G2-R7, G2-R8 | APPROVED as proposed |
| G2-R5 | APPROVED: Admin only; immutable once referenced in a published Design (§10) |
| G2-R9 (REV-1) | APPROVED, wording in §7.1 |
| G2-R5b (REV-4) | APPROVED (§10) |
| G2-R10 (REV-3) | APPROVED: supporting products are not placed geometrically (§6.1) |
| MIG-01, MIG-02 | OPEN |
| REV-2, REV-5, REV-6, REV-7 | No approval granted |
| A-11 Consultant replacement interaction (G2-R5, G2-R10) | OPEN |
| G2-R5b: SKU creation with PRIMARY | Decided by the corrected interpretation (point 4) |
| Observation on G2-R5b: existing PRIMARY SKUs (MIG-01) | Recorded, not decided (§10) |
| Observation on G2-R5: SKUs that enter a project only through Consultant replacement (A-11) | Recorded, not decided (§10) |

G2-R1 to G2-R10 and G2-R5b are approved. The amendment is **not fully approved** while MIG-01, MIG-02, REV-2,
REV-5, REV-6, REV-7 and the A-11 interaction are open, and it must still be reconciled into G2. No implementation authorization is granted.

- OD-Q33 remains frozen.
- OD-C12 remains binding.
- F-06, F-12 and F-13 remain FAIL until the approved contract is implemented and the corresponding regression tests
  pass.
- The two-BOM architecture remains unchanged.

**Document status: DRAFT — AWAITING OWNER APPROVAL.**

| Role | Name | Decision | Date |
|---|---|---|---|
| Product Truth owner | | | |
| G2 contract owner | | | |
