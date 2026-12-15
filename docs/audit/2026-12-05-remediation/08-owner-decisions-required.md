# 08 — Owner Decisions Required

| | |
|---|---|
| **Date** | 2026-12-05 |
| **Status** | **Every item below is OPEN.** Each "Recommendation" is the developer's proposal for discussion. **None is an approval**, and none has been implemented |
| **Already decided (not re-opened here)** | OD-Q33 (FROZEN); OD-C12 decisions 1–7; G2-R1..R9; G2-R5b (corrected). Recorded in `docs/decisions/engineering-decisions.md` |

## Part A — Product Role questions (carried over, unchanged in status)

### A.1 G2-R10 — Geometric placement of supporting products

| | |
|---|---|
| Question | Can connectors and trims (`SUPPORTING_PRODUCT` SKUs) have geometric placements in a Zone? If so, must a PANEL placement exist in the same Zone, and how do they interact with Zone completeness? |
| Impact | Placement acceptance in Design and Project; the Designer canvas offering; F-13 counting tests |
| Affected modules | design (`PlacementRules`, `DesignService`), project (`ActualPlacementRules`), frontend (`DesignerCanvas`), product (role read) |
| Options | **R10-A** supporting products are never placed geometrically (BOM lines only). **R10-B** they may be placed, are excluded from counting, and need a PANEL placement in the same Zone. **R10-C** they may be placed freely and are excluded from counting |
| Consequences | R10-A: simplest; the canvas must stop offering them, and existing placements of supporting SKUs need a migration decision. R10-B: keeps visual placement; adds a same-Zone dependency rule. R10-C: least restrictive, but creates placements that carry no meaning for completeness |
| Recommendation (not approved) | **R10-A**. It matches the BOM-anchor model (supporting products belong to a panel line) and adds no rule beyond it. The F-13 counting fix (S-5/S-6) can proceed without this decision |
| Status | **OPEN** |

### A.2 Q-ROLE-1 — Anchor target of OPTION and anchored ADD-ON lines

| | |
|---|---|
| Question | Must OPTION and anchored ADD-ON BOM lines anchor to a **PANEL-role** PRIMARY line specifically, or may they anchor to any PRIMARY line, including a supporting product? |
| Impact | `BomValidator` anchor checks (IA-02); S-4b; the BOM editor anchor picker |
| Affected modules | bomcalculation, design, project (through BOM validation), frontend `BomEditor` |
| Options | **Q1-A** PANEL only. **Q1-B** any PRIMARY line (status quo, IA-02) |
| Consequences | Q1-A: OPTION sheets always attach to the panel and the TPS reads unambiguously; existing BOMs anchored to connectors become invalid (see MIG-02). Q1-B: no migration impact, but an OPTION may hang off a trim |
| Recommendation (not approved) | **Q1-A** |
| Status | **OPEN**. S-4b waits |

### A.3 Q-ROLE-2 — PRIMARY use of a SKU without a role before publication

| | |
|---|---|
| Question | May a draft Design, or an Actual BOM, use as PRIMARY a SKU that has no Product Role yet? |
| Impact | S-4c; Designer workflow during catalogue migration; REV-5 |
| Affected modules | bomcalculation, design, project, product (role exposure) |
| Options | **Q2-A** reject at every save. **Q2-B** allow in drafts, block at publication and at Actual BOM validate. **Q2-C** allow everywhere and report a warning |
| Consequences | Q2-A: strict; blocks work until every SKU has a role. Q2-B: work continues and the gate sits at the authority points. Q2-C: role-less SKUs can reach the TPS |
| Recommendation (not approved) | **Q2-B**, together with MIG-01 |
| Status | **OPEN** |

### A.4 MIG-01 — Existing PRIMARY SKUs without a verified role

| | |
|---|---|
| Question | When the role is introduced, how are existing PRIMARY-permitted SKUs without an owner-verified role treated? |
| Impact | Production migration for S-1/S-3; whether the migration can fail |
| Affected modules | product (migration, data), design/project (validation through Q-ROLE-2) |
| Options | **M1-A** the migration fails until every role is supplied. **M1-B** the migration leaves the role null and new PRIMARY use is blocked until Admin sets it. **M1-C** the role is inferred by function (the code pattern), then owner-verified |
| Consequences | M1-A: safest data, but blocks deployment. M1-B: deployable, with Admin follow-up work. M1-C: risks a wrong role (OD-C12 decision 6 requires owner verification) |
| Recommendation (not approved) | **M1-B**, with an Admin report of SKUs lacking a role |
| Status | **OPEN** |

### A.5 MIG-02 — Existing published Designs and protected BOMs that violate the corrected rules

| | |
|---|---|
| Question | Existing published Designs or protected Actual BOMs that break F-12/F-13 under the corrected rules: block them, or report them? |
| Impact | Whether projects can be created from such designs; TPS regeneration of protected projects |
| Affected modules | design, project, tps (regeneration only) |
| Options | **M2-A** report only; history unchanged. **M2-B** block new projects from violating designs; protected projects untouched. **M2-C** block both |
| Consequences | M2-A: no disruption; known-bad designs remain usable. M2-B: stops propagation and preserves protected history. M2-C: breaks the immutability of protected records |
| Recommendation (not approved) | **M2-B**. Protected records are never rewritten |
| Status | **OPEN** |

### A.6 A-11 — Consultant variant replacement

| | |
|---|---|
| Question | Is the Consultant's variant swap limited to the same family, category and profile (current code)? How is the Product Role handled for SKUs that enter only through a project? |
| Impact | `VariantSelectionPolicy`; role lock scope (ADR-Q1) |
| Affected modules | project, product (read) |
| Options | **A11-A** same family/category/profile (status quo). **A11-B** additionally require the same Product Role. **A11-C** a wider replacement set defined by G2 |
| Consequences | A11-B prevents a panel being swapped for a connector variant; A11-C needs G2 content |
| Recommendation (not approved) | **A11-B** |
| Status | **OPEN** (REQUIRES APPROVAL) |

### A.7 ADR AB-01 — Product Role lock at publication (PROPOSED), with ADR-Q1..Q3

| | |
|---|---|
| Question | Approve `ProductRoleLockApi.lockForPublication(skuIds)` running synchronously in the publication transaction (`Propagation.MANDATORY`), with a `product.sku_role_lock` table and FOR UPDATE ordering? |
| Sub-questions | **ADR-Q1** lock scope: PRIMARY-use SKUs only, or every referenced SKU. **ADR-Q2** whether to record the first source (proposed: no). **ADR-Q3** whether locks survive a withdrawn design (Q-16) |
| Impact | Enforcement of approved G2-R5/G2-R5b |
| Affected modules | product (new API and table), design (publication calls it) |
| Options | **AB-A** approve as proposed. **AB-B** an event-based lock after commit (weaker: a window without a lock). **AB-C** no lock, with role changes checked at Admin save time against Design through a new dependency (product → design, **violates G4 §11.1**) |
| Consequences | AB-A keeps the dependency direction (design → product) and is atomic. AB-B is eventually consistent. AB-C is not acceptable under G4 |
| Recommendation (not approved) | **AB-A**, ADR-Q1 = PRIMARY-use SKUs, ADR-Q2 = no, ADR-Q3 = locks remain |
| Status | **PROPOSED / OPEN** |

## Part B — New decisions raised in Phase 1

| ID | Question | Affected | Options | Recommendation (not approved) | Status |
|---|---|---|---|---|---|
| C-09 / TR-30 | Who may read, change and download a project and its TPS? | project, tps (endpoints), security | S-A / S-B / S-C / S-D (report 02 §1.1) | — | **DECIDED 2026-12-05: S-A (creator only).** Implemented in `b56cf6f`. Consequences S-A-1..S-A-5 in report 10 §4 (reassignment, Admin access) remain open |
| AUTH | Production authentication mechanism, IdP, lockout and user administration | security, frontend | AUTH-1/2/3 (report 02 §4) | AUTH-3 (OIDC, BFF) | **OPEN** |
| R-01 authorization | Authorize CC-1 (row locks) and the concurrency test? Not a business decision | project (and design, same pattern) | CC-1 / CC-2 / CC-3 (report 05 §3) | — | **GRANTED 2026-12-05: scope [b] with concurrency test.** Implemented in `ef3ff0b`. CC-3 and the design-module race not authorized |
| R-01-LU | Must two editors of one PREPARED Actual BOM get a stale-write rejection (needs an If-Match/version API contract)? | project, frontend, G2 contract | Last-writer-wins (status quo) / version check | Decide with G2 contract work | **OPEN** |
| D-08 | Approve the V7 index migration as drafted? | design, project, product schemas | Approve / amend / defer | Approve as drafted | **Submitted for review** |
| O-1 | Should a missing `lines` field be rejected rather than treated as an empty BOM? | design, project API | Reject (422) / keep | Reject; decide with the G2 API contract | **OPEN** |

Further open items raised in Phase 2 (report 10 §4):

| ID | Question | Status |
|---|---|---|
| ADMIN-READ | May Admin read all projects (support and oversight)? Not chosen in the Phase 2 authorization; Admin has no project access, as before | **OPEN** |
| S-A-REASSIGN | How is a project handled when its creator leaves (S-C reassignment)? | **OPEN** |
| R-01-DESIGN | Authorize the same row-lock treatment for design edits vs. publication (unverified race)? | **OPEN** |

## Part C — Developer assumptions A-01..A-27 (all REQUIRES APPROVAL unless already closed)

Status is taken from `docs/compliance/compliance-audit-v1.1.md` §6:

- **Already closed or withdrawn, not re-opened:** A-14 (withdrawn by C-03), A-16 and A-17 (closed by OD-Q33), A-24
  (closed by C-02).
- **Superseded:** A-18 (superseded by OD-C12; the code still implements it until C-12; see report 04).

Impact, affected modules and the main consequence for each open item are given below. "Keep" means: approve the
current behaviour as implemented.

| ID | Question (assumption as implemented) | Affected | Options | Consequence if changed | Recommendation (not approved) |
|---|---|---|---|---|---|
| A-01 | Geometry precision: integer µm, quantization, ±100 m, 1 mm² area, arc chords ≤ 0.5 mm / ≤ 10° | design (geometry) | Keep / set other tolerances | Re-baseline geometry tests | Keep |
| A-02 | Geometry beyond the layout boundary is rejected, never clipped | design | Keep / clip | Clipping needs new topology rules | Keep |
| A-03 | Unitless DXF read as mm; unit override and origin offset | design, frontend | Keep / require a unit | Upload flow change | Keep |
| A-04 | L-corner = two independent layouts A and B | design, project, tps | Keep / joined model | Large geometry change | Keep, pending G1 |
| A-05 | Publication reference `{designId}-P{n}` | design | Keep / other format | Id change in TPS text | Keep |
| A-06 | Unpublish exists and keeps project snapshots | design, project | Keep / remove unpublish (Q-16) | Affects ADR-Q3 | Decide with Q-16 |
| A-07 | SKU deletion = retirement; physical delete blocked | product | Keep | — | Keep |
| A-08 | Protected = immutable; TPS may be regenerated | project, tps | Keep / allow reopen | R-01 fix assumes Keep | Keep |
| A-09 | Preparing Consultant also approves | project | Keep / four-eyes | Needs an approver role or assignment | Owner policy; no recommendation |
| A-10 | Actual BOM edited in the Consultant Canvas | frontend | Keep / separate screen | UI only | Keep |
| A-11 | Variant swap within family/category/profile | project | See A.6 | — | See A.6 |
| A-12 | Consultant may move a placement within its source Zone | project | Keep / forbid moves | — | Keep |
| A-13 | Site adaptation categories (5 values) | project | Keep / G2 list | Enum change | Replace with the G2 list when supplied |
| A-15 | "Copy Reference BOM" pre-fills Actual BOM quantities on request | project | Keep / start empty | Workflow change | Keep |
| A-19 | Placeholder CPD with 11 invented parameters | product, design, project | Replace with G3 | — | Replace when G3 is supplied (blocked) |
| A-20 | Illustrative sample catalogue (dev only) | product (dev data) | Keep dev-only / owner data | — | Keep dev-only |
| A-21 | Id formats `DSN-`, `PRJ-`, `TPS-yyyyMMdd-`, `PROT-` | all | Keep / non-sequential document ids | Relates to R-03 | Keep, but make TPS ids non-sequential with C-09 |
| A-22 | HTTP Basic, users from configuration | security | See AUTH | — | See AUTH |
| A-23 | Actual dimensions limited to (0, 100 000] mm | project | Keep / G2 limits | — | Keep until G2 |
| A-25 | TPS section structure and contents | tps | Keep / G2 structure | Template change | Replace with G2 when supplied |
| A-26 | Draft designs can be deleted | design | Keep / archive only | — | Keep |
| A-27 | Default layout size 4000 × 2800 mm | design | Keep / no default | UI only | Keep |
