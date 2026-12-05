# 04 — Product Role Defects (D-03, D-04, D-05)

| | |
|---|---|
| **Date** | 2026-12-05 |
| **Status** | **No change made. Not authorized, and partly blocked by open owner decisions.** |
| **Governing records** | `docs/contracts/g2-amendment-primary-product-role-v1.0.md` (rev. 8), `docs/compliance/product-role-assessment-v1.1.md`, `docs/decisions/adr-ab-01-product-role-lock.md` (PROPOSED), `docs/decisions/engineering-decisions.md` (OD-C12, G2-R1..R9, R5b) |

These defects violate approved rules (frozen OD-Q33 and the OD-C12 decisions). However, the correction needs:

- G2 reconciliation;
- architecture approvals ARCH-P1..P3;
- explicit implementation authorization.

Parts of the correction also depend on decisions that are **still open**: G2-R10, Q-ROLE-1, Q-ROLE-2, MIG-01,
MIG-02, A-11 and ADR AB-01 (ADR-Q1..Q3). None of them is closed here (report 08).

## D-03 (F-12) — Anchored second panel escapes OD-Q33 BOM cardinality

| Field | Content |
|---|---|
| Original audit reference | Report 4 D-03; compliance audit v1.1 F-12; Report 7 P0-1 |
| Root cause | `BomValidator` (around line 137) excludes any PRIMARY line that has a `primaryAnchorLineNo` from the per-Zone Primary count (A-18 heuristic). With no Product Role, a second panel declared as "anchored" is not counted |
| Actual correction | None |
| Files changed / tests added / executed | None. The existing test `BomValidatorTest.anchoredPrimaryChildItemsDoNotCountAsOwningPrimaries` (line 130) still asserts the defective behaviour; it will be replaced with S-4a (P1-8) |
| Verification result | Defect stands (unchanged since audit) |
| Required to proceed | Implementation authorization for S-1 (Product Role in Product Truth) and S-4a (role-based counting). S-4a is independent of Q-ROLE-1 only if the owner accepts that IA-02 (OPTION anchors to any PRIMARY) stays unchanged until Q-ROLE-1 is decided |
| Remaining risk | A Reference or Actual BOM can contain two panels in one Zone and reach the TPS |

## D-04 (F-13) — Placement rules count connectors and trims as Primary

| Field | Content |
|---|---|
| Original audit reference | Report 4 D-04; F-13; Report 7 P0-2 |
| Root cause | `PlacementRules.java:39`, `:65` and `ActualPlacementRules.java:33` count every PRIMARY-classified placement, with no role to separate PANEL from supporting products (approved OD-C12 decision 5: count PANEL only) |
| Actual correction | None |
| Required to proceed | S-1, then S-5/S-6, with authorization. **Whether supporting-product placements are accepted at all is G2-R10 (OPEN).** The counting correction must not decide it |
| Remaining risk | A connector placed in a Zone blocks the panel, or is counted as the panel, for Zone completeness |

## D-05 (F-06) — No Product Role; supporting-product anchors not enforced

| Field | Content |
|---|---|
| Original audit reference | Report 4 D-05; F-06; DB-4 |
| Root cause | Product Truth has no role attribute (V2). `BomValidator` around lines 104 and 107 cannot check that connectors/trims anchor to a PANEL line in the same Zone (approved G2 decisions) |
| Actual correction | None |
| Required to proceed | S-1 (schema + API), S-2 (lock, ADR AB-01 approval and ADR-Q1..Q3), S-3 (dev data roles), production migration (MIG-01, MIG-02), S-4a; S-4b waits for Q-ROLE-1; S-4c waits for Q-ROLE-2 |
| Remaining risk | Supporting products may be anchored to anything, or to nothing |

## Why none of this was implemented in Phase 1

- Implementation authorization was given for D-01/D-02 only.
- The instruction "Don't resolve open decisions by assumption" applies directly. In particular, S-4b decides Q-ROLE-1
  by implication, S-4c decides Q-ROLE-2, and any placement acceptance change decides G2-R10.
- A Product Role migration needs MIG-01 and MIG-02.
