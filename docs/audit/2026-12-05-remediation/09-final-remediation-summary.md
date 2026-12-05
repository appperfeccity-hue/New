# 09 — Final Remediation Summary (Phase 1)

| | |
|---|---|
| **Date** | 2026-12-05 |
| **Branch** | `ccr-37d4b53a-m4czd4` |
| **Baseline** | `e3332b9` (= origin at start) |
| **Local commits** | `ed86972` code fix D-01/D-02 + regression tests; the following commit holds these reports (docs only) |
| **Pushed** | **No.** Awaiting explicit push authorization |

This summary does **not** declare the implementation compliant or production-ready.

> **Phase 2 addendum (2026-12-05).** R-01 (scope [b]) and N-01 (C-09 option S-A) were authorized and corrected
> locally in `ef3ff0b` and `b56cf6f`; see [report 10](10-phase2-r01-n01-remediation.md). Clean `mvn verify`: 151
> tests, 0 failures. Still not pushed. The tables below describe the Phase 1 position. R-01 and N-01 are no longer
> open, except for the design-module publish race and R-03 id predictability.

## 1. What changed

| Finding | Correction | Evidence | Result |
|---|---|---|---|
| D-01 | Unknown or wrongly cased BOM classification → 422 module problem (design and project) | T-5, T-6, T-7 (report 07) | Corrected, local |
| D-02 | Null BOM line element → 422 module problem (design and project) | T-5, T-6, T-7 | Corrected, local |

Files changed (code commit):
- `backend/src/main/java/com/perfeccity/wallcraft/design/internal/referencebom/ReferenceBomValidation.java`
- `backend/src/main/java/com/perfeccity/wallcraft/design/internal/service/DesignService.java`
- `backend/src/main/java/com/perfeccity/wallcraft/project/internal/actualbom/ActualBomValidation.java`
- `backend/src/main/java/com/perfeccity/wallcraft/project/internal/service/ProjectService.java`
- `backend/src/test/java/com/perfeccity/wallcraft/integration/WallcraftFlowIntegrationTest.java`

Docs commit: `docs/audit/2026-12-05-remediation/` reports 01–09, `README.md` and `evidence/live-probe.py`.

## 2. What was deliberately not changed

| Item | Reason |
|---|---|
| Data-level authorization (N-01/R-03) | Needs the C-09/TR-30 business decision; no new authority created |
| R-01 concurrency | Confirmed; correction CC-1 proposed. Needs implementation authorization |
| Authentication (D-09), DB-5 | Owner architecture decision; recommendation in report 02 §4 |
| Logging (D-06/D-07) | Not authorized |
| Index migration (D-08) | Submitted for review only; **not added** to `db/migration` |
| Frontend tests / lint (D-10), D-13, D-16 | Not authorized |
| Product Role defects (D-03/D-04/D-05) | Not authorized; partly blocked by open decisions |
| Historical migrations V1–V6 | Never modified |
| O-1 (missing `lines` clears the BOM) | API-contract question |

## 3. Open decisions

- G2-R10, Q-ROLE-1, Q-ROLE-2, MIG-01, MIG-02, A-11, ADR AB-01 (ADR-Q1..Q3).
- The open items among A-01..A-27.
- New in Phase 1: C-09/TR-30, AUTH, R-01 authorization, R-01-LU, D-08 migration review, O-1.

Details are in report 08. All are **OPEN**.

## 4. Remaining defects (open after Phase 1)

| Severity | Items |
|---|---|
| High / P0 | R-01 (**confirmed**: protected Actual BOM modified after protection); N-01/R-03 (**confirmed**: cross-Consultant read of projects and TPS); D-03, D-04, D-05 (Product Role, OD-Q33 enforcement); D-09 (production authentication) |
| High, blocked | D-11 (CPD gating, needs G3) |
| Medium | D-06/D-07 logging; D-08 indexes; D-10 frontend tests/lint; D-12 (F-07); unverified races of the same pattern (report 05 §3.2) |
| Low | DB-2, DB-5, D-13..D-16; O-1 |

## 5. Developer-readiness assessment

**Not developer-ready.** The reasons are the same as in the audit, unchanged by this phase:

- L3 v1.4 is itself not developer-ready;
- G1, G2 and G3 are not supplied, so 28 traced requirements remain BLOCKED;
- the G2 amendment awaits reconciliation into G2;
- the decisions listed in §3 are open.

Phase 1 removed one class of robustness defect (D-01/D-02) and added regression protection. It did not change the
governance position.

## 6. Production-readiness assessment

**Not production-ready.** The following remain:

- two confirmed integrity and confidentiality defects: R-01 and N-01;
- the OD-Q33 enforcement defects (D-03/D-04/D-05);
- non-production authentication (D-09);
- no frontend tests;
- no operational logging;
- unverified MinIO/S3 storage;
- TR-04 backup / disaster recovery not implemented.
