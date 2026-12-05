# 01 — Remediation Baseline

| | |
|---|---|
| **Date** | 2026-12-05 |
| **Phase** | Remediation Phase 1 (post-audit) |
| **Audit referenced** | `docs/audit/2026-12-05/` (reports 1–7), code baseline `20ba1b1`, docs-only follow-up `e3332b9` |
| **Baseline commit** | `e3332b9` on `ccr-37d4b53a-m4czd4`, equal to `origin/ccr-37d4b53a-m4czd4`, clean working tree |
| **Authorization received** | "Authorize D-01/D-02 input validation fix with regression tests". **Nothing else is authorized for implementation.** |
| **Push** | **Not pushed.** Local commits only, as instructed ("Do not push changes without explicit authorization") |
| **Updated** | 2026-12-05, Phase 2: rows R-01 and N-01 of the tracking table (report 10) |

## 1. How the baseline was established

| # | Step | Command / method | Result |
|---|---|---|---|
| B-1 | Git state | `git status`, `git log`, `git rev-parse HEAD origin/…` | HEAD `e3332b9` = origin; no local changes |
| B-2 | Backend build and tests | `mvn -B verify` (repository root) | **BUILD SUCCESS, 146 tests, 0 failures, 0 errors, 0 skipped**, exit 0 |
| B-3 | Frontend + Babylon build | `npm run build` (root workspace) | **Exit 0.** Vite warning: `Wall3D` chunk 1,114.97 kB |
| B-4 | Frontend + Babylon tests | `npm test` | babylon-core **2 files, 15 tests passed**; frontend **"No test files found"** (`--passWithNoTests`), exit 0 |
| B-5 | Live probes | Baseline jar (`e3332b9` build, copied before any change) on PostgreSQL 16 (`postgres:16-alpine` container), dev profile, users designer, consultant, consultant2 (a second Consultant added via `SPRING_APPLICATION_JSON` for the probe only); script `evidence/live-probe.py`, phases `setup`, `inputs`, `tps`, `race` | See §2 |

## 2. Live baseline reproduction (B-5)

### 2.1 D-01 / D-02 — malformed BOM input

| Probe | HTTP |
|---|---|
| Reference BOM `POST …/reference-bom/validate`, classification `FOO` | **500** (Spring default body: `timestamp`, `status`, `error`, `path`) |
| Reference BOM `PUT …/reference-bom`, classification `FOO` | **500** |
| Reference BOM validate, `{"lines":[null]}` | **500** |
| Reference BOM save, `{"lines":[null]}` | **500** |
| Actual BOM `POST …/actual-bom/preview`, classification `FOO` | **500** |
| Actual BOM `PUT …/actual-bom`, classification `FOO` | **500** |
| Actual BOM preview, `{"lines":[null]}` | **500** |
| Actual BOM save, `{"lines":[null]}` | **500** |
| Reference BOM validate, classification `primary` (lower case) | **500** (new observation; same root cause as D-01) |
| Reference BOM validate, valid line (control) | 200, no violations |
| Reference BOM save, body `{}` (no `lines`) | 200: an empty BOM is saved (observation O-1, §4) |

### 2.2 N-01 / R-03 — TPS and project access by another Consultant

Consultant A (`consultant`) created project `PRJ-00002`, protected it and generated `TPS-20261205-00001`. Consultant B
(`consultant2`) then sent:

| Request by Consultant B | HTTP |
|---|---|
| `GET /api/project/projects/PRJ-00002` | **200**: full project detail |
| `GET /api/tps/documents/TPS-20261205-00001` | **200**: metadata |
| `GET /api/tps/documents/TPS-20261205-00001/content` | **200**: the PDF |
| `GET /api/project/projects/PRJ-00002/tps/TPS-20261205-00001/content` | **200**: the PDF |
| `GET /api/project/projects` | **200**: A's project is listed |

**Confirmed.** Access control is role-level only. The finding extends beyond TPS to every Project Truth record.

### 2.3 R-01 — Actual BOM lifecycle race

The probe sequence was:

1. Project `PRJ-00003` started in state PREPARED with lines (1, PRIMARY, 24), (2, OPTION, 2) and (3, ADHESIVE, 6).
2. A separate `psql` session took `LOCK TABLE project.actual_bom_line IN EXCLUSIVE MODE`.
3. A `PUT …/actual-bom` request carrying lines (1, 999) and (3, 99) was sent. It passed the PREPARED state check and
   then blocked on the delete.
4. While that request was blocked, `validate`, `approve` and `protect` were sent. Each returned **200**.
5. The lock was released. The blocked save then completed and returned **200**.

| Final observation | Value |
|---|---|
| State | **PROTECTED** (`PROT-PRJ-00003-…`) |
| Lines | **(1, 999), (3, 99)**: line 2 deleted, quantities changed **after protection** |

**Confirmed.** A protected Actual BOM can be changed by a save that read the PREPARED state before protection.

The table lock only widens the timing window; it does not create the interleaving. Under ordinary load the same
interleaving needs two requests to overlap within milliseconds. The probe shows that nothing in the code prevents it.

## 3. Remediation tracking table

Status values:
- **IMPLEMENTED (local)**: committed locally, not pushed.
- **PLAN ONLY**: authorization not given.
- **BLOCKED**: an owner decision or a missing document is required.

| Finding | Severity | Root cause | Required correction | Approval requirement | Implementation status | Test evidence | Final result |
|---|---|---|---|---|---|---|---|
| D-01 | High (P1) | `Enum.valueOf` on unvalidated request text in `ReferenceBomValidation.request`, `ActualBomValidation.request` | Reject unknown classification with 422 module problem before conversion | **Granted** | **IMPLEMENTED (local)**, commit `ed86972` | New integration tests fail on baseline (500), pass with fix; `mvn verify` 147/147; live re-probe 422 | **Corrected** (not pushed) |
| D-02 | Medium (P1) | `toInputs` dereferences each line without null check | Reject null line elements with 422 | **Granted** | **IMPLEMENTED (local)**, `ed86972` | As D-01 | **Corrected** (not pushed) |
| R-01 | **High (P0)**, confirmed | No row lock or version check between the state check (`preparing`) and the line replacement; `protect` does not serialize with in-flight saves | Serialize lifecycle transitions and edits per project (CC-1) | **Granted 2026-12-05: scope [b] with concurrency test** | **IMPLEMENTED (local)**, `ef3ff0b` (Phase 2, report 10) | `ProjectConcurrencyIntegrationTest` 2 tests: fail on old code, pass with fix; clean `mvn verify` 151/151; live re-probe | **Corrected in project module** (not pushed). Design publish race still open |
| N-01 / R-03 | High (P0) | Role-only authorization; no owner relation used on project or TPS reads; sequential ids | Data-level authorization per record | **Decided 2026-12-05: C-09 option S-A (creator only)** | **IMPLEMENTED (local)**, `b56cf6f` (Phase 2, report 10) | `ProjectAccessIntegrationTest`: fails on old code, passes with fix; live re-probe | **N-01 corrected** (not pushed); R-03 id predictability remains (A-21) |
| D-09 | High (P0 for production) | HTTP Basic, configuration users, no lockout, no user management (A-22) | Production authentication mechanism | **Owner architecture decision** (report 02 §4) | **PLAN ONLY** | Audit P-5 (no lockout) | Open |
| DB-5 | Low | `application.yml` defaults the DB password to `wallcraft` | Fail fast outside dev | Implementation authorization | **PLAN ONLY** | Inspection | Open |
| D-06 / D-07 | Medium | Only one class logs (`BootstrapUsers`); no correlation id | Operational logging of transitions and errors | Implementation authorization; the audit-trail content waits on Q-07 | **PLAN ONLY** | Inspection | Open |
| D-08 | Medium | No secondary indexes on several FK / filter columns | Additive migration V7 (report 05 §2) | **Migration review before apply** | **PROPOSED, not applied** | Inspection | Open |
| D-10 | Medium | No frontend tests or linter | Add tests and lint | Implementation authorization | **PLAN ONLY** | B-4 | Open |
| D-03 / D-04 / D-05 (F-12, F-13, F-06) | High (P0) | Product Role absent | Assessment v1.1 S-1..S-9 | G2 reconciliation, ARCH approvals, G2-R10, Q-ROLE-1/2, MIG-01/02, ADR AB-01 | **BLOCKED** | Audit report 4 | Open |
| D-11 (F-05) | High | CPD parameters not wired | Wire to workflow | G3 missing | **BLOCKED** | — | Open |
| D-12 (F-07) | Medium | 3D environments not isolated | Three environments | Scope decision C-10 | **BLOCKED** | — | Open |
| D-13..D-16 | Low | Housekeeping (tsbuildinfo in git, unused members, wording, bundle size) | Report 7 P3 | Implementation authorization | **PLAN ONLY** | — | Open |
| O-1 | Observation | A missing `lines` field is treated as an empty list, so the BOM is cleared | Decide whether an explicit empty list is required | Owner / API contract (G2) | **Not changed** | §2.1 | Open |

## 4. Observations recorded at baseline

- **O-1.** `PUT …/reference-bom` with `{}` saves an empty Reference BOM, because the controller maps a missing `lines`
  to `List.of()`. The same mapping applies to the Actual BOM. An empty Reference BOM on a draft is not rejected by any
  rule; publication then fails. Whether an absent field should be treated as malformed is an API-contract question
  for G2. It was **not changed**.
- **O-2.** The same lack of serialization (R-01) exists for the other `preparing(...)` mutators: dimensions,
  placements, adaptations and the Reference BOM copy. It exists in the design module for `editable(...)` and
  `publish`: a Reference BOM save racing a publication. These were **not probed**. They are listed as unverified risks
  in report 05.
