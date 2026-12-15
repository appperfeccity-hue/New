# 10 — Remediation Phase 2: R-01 and N-01

| | |
|---|---|
| **Date** | 2026-12-05 |
| **Authorization** | "Authorize R-01 scope [b] with concurrency test; C-09 option S-A" |
| **Commits** | `ef3ff0b` R-01; `b56cf6f` N-01; the following docs commit. All local, **not pushed** |
| **Not authorized, therefore not done** | DB trigger CC-3; optimistic version / If-Match (R-01-LU); the design-module publication race; authentication; index migration; Product Role work |

## 1. R-01 — Protected Actual BOM changed after protection

| Field | Content |
|---|---|
| Finding ID | R-01 (confirmed in Phase 1, report 01 §2.3) |
| Original audit reference | Report 4 R-01; Report 5 DB-3; Report 7 P0-4; remediation report 05 §3 (option CC-1) |
| Root cause | The state check (`preparing`, `requireState`) and the write it guards ran without any lock on the project. A save that read PREPARED could be overtaken by validate, approve and protect, and then write into the PROTECTED project |
| Actual correction | `ProjectConfigurationRepository.findByIdForUpdate` (`@Lock(PESSIMISTIC_WRITE)`, i.e. `SELECT … FOR UPDATE`). `ProjectService.getForUpdate` uses it in `validate`, `approve`, `protect` and `reopen`, and through `preparing` in every edit during preparation (**scope [b]**): `update`, `setDimensions`, `configurePlacement`, `addAdaptation`, `removeAdaptation`, `copyReferenceBom`, `saveActualBom`. The project row is now the single serialization point per project |
| Resulting behaviour | An edit that has passed its state check holds the row until it commits. A concurrent validate waits, then validates what was saved. An edit arriving after protection waits for protect to commit, then sees PROTECTED and gets **409 PROJECT_LOCKED**. No new rule: this enforces the existing "protected = unchangeable" behaviour |
| Files changed | `project/internal/persistence/ProjectConfigurationRepository.java`, `project/internal/service/ProjectService.java` |
| Tests added | `ProjectConcurrencyIntegrationTest` with 2 tests: an Actual BOM save racing the lifecycle, and a site adaptation racing the lifecycle. A separate DB session holds `LOCK TABLE … IN EXCLUSIVE MODE` on the table the edit writes, so the edit stops between its state check and its write while validate, approve and protect are sent. Assertions: all lifecycle steps 200; the edit 200 or 409; the project content at protection (state, reference, Actual BOM, layouts, adaptations) equals the stored content afterwards; a later edit gives 409 and changes nothing. Helper `FlowFixtures` (published design, prepared project) |
| Tests executed | Fixed code: 2/2 pass. Main code reverted (`git stash push -- backend/src/main`): **2/2 fail**, for example "expected quantity 24.0 but was 999.0", matching the Phase 1 live result. Full `mvn -B clean verify`: see §3 |
| Live verification | Rebuilt jar, phase `race`. Validate did **not** finish while the save was blocked: it waited for the save. Then validate, approve and protect returned 200 on the saved lines (999, 99), and the final PROTECTED content equals what protection saw. Compare the baseline, where protect completed first and the save then overwrote the protected lines |
| Remaining risks | (1) A lock wait has no timeout. A long-running edit delays lifecycle calls on the same project only, and transactions are short. (2) The design-module race (Reference BOM or placement edit vs. `publish`) has the same pattern; it is **not covered** because it was not in the authorization. (3) Two editors of the same PREPARED project still get last-writer-wins (R-01-LU, open). (4) No database-level guard (CC-3, not chosen) |

**Process note.** The first R-01 commit (`ba76b3a`, local only) passed an incremental `mvn verify` but failed
`mvn clean verify`. A Javadoc phrase in double quotes containing a comma broke Spring Modulith's documentation
parser (`ArchitectureTest.writesDocumentation`). This was confirmed by re-running the clean build with and without
the phrase. The wording was changed and the commit amended before anything was pushed, giving `ef3ff0b`. All results
below come from **clean** builds.

## 2. N-01 — Cross-Consultant access to projects and TPS

| Field | Content |
|---|---|
| Finding ID | N-01, R-03 (confirmed in Phase 1, report 01 §2.2) |
| Original audit reference | Report 4 N-01/R-03; Report 7 P1-4; remediation report 02 §1 |
| Owner decision | **C-09 option S-A: creator only** |
| Root cause | Authorization was by role and URL only. No record-level check, although `created_by` was stored |
| Actual correction | New `project/internal/service/ProjectAccess`: the current user must equal `project_configuration.created_by`. It fails closed when there is no authenticated user or the creator is null. Applied at every point where a project is loaded for a user: `ProjectService.get` and `getForUpdate` (all edits, lifecycle, preview, variance, TPS generation); `ProjectQueryService.detail`, `listSummaries` (new `findByCreatedByOrderByUpdatedAtDesc`), `tpsContent`, and the module API `listProjects`/`getProject`. The unfiltered `findAllByOrderByUpdatedAtDesc` was removed. Inaccessible projects answer **404**, the same as unknown ids. `AccessRules`: the `/api/tps/**` Consultant grant was removed, so those routes fall through to `denyAll` (**403 for every role**). TPS documents are reachable only through `/api/project/projects/{id}/tps/{doc}/content` after the project check |
| Architecture | No new module, dependency or authority. Project Truth (owner of the project ↔ TPS association, C-01) decides access, and `tps` is unchanged. The frontend already used only the project route (`ProjectPdf.tsx`), so it is unchanged |
| Files changed | `ProjectAccess.java` (new), `ProjectService.java`, `ProjectQueryService.java`, `ProjectConfigurationRepository.java`, `security/internal/authorization/AccessRules.java`; tests: `ProjectAccessIntegrationTest.java` (new), `WallcraftFlowIntegrationTest.java` (role matrix: `/api/tps/documents/X` and `/content` for consultant now 403), `application-test.yml` (test user `consultant2`) |
| Tests added | `ProjectAccessIntegrationTest.anotherConsultantCannotReadChangeOrDownloadAProject`. Consultant B is checked against Consultant A's project: (a) the list does not contain it; (b) 15 endpoints in PREPARED state (detail, update, dimensions, placement, add/remove adaptation, copy reference, preview, save, variance, validate, approve, protect, reopen, generate TPS) each give 404, the body carries none of A's data, and A's project is unchanged afterwards; (c) after A protects and generates a TPS, B gets 404 on content, generate and detail; (d) the direct `/api/tps/documents/{id}` and `/content` give 403 for **both** A and B; (e) an unknown project id gives the same 404. A still downloads its own PDF (200, `%PDF`) |
| Tests executed | Fixed code: pass. Main code reverted: `ProjectAccessIntegrationTest` **fails** (B's list contains A's project) and the 2 updated role-matrix rows **fail**. Full clean verify: §3 |
| Live verification | Rebuilt jar, phase `tps`. B: project detail 404, project TPS content 404, list `[]`, direct TPS metadata/content 403. A: direct TPS route 403, project TPS content 200 (PDF) |
| Remaining risks | See §4 |

## 3. Verification (executed)

| # | Command | Result |
|---|---|---|
| V-1 | `mvn -B -q test -Dtest=ProjectConcurrencyIntegrationTest` on fixed code / with main code stashed | Pass / **2 failures** (defect reproduced) |
| V-2 | `mvn -B -q clean test -Dtest=ArchitectureTest` with the original Javadoc | **1 error** (`writesDocumentation`): the cause of the amend |
| V-3 | `mvn -B clean verify` at the amended R-01 commit (N-01 work stashed) | **BUILD SUCCESS, 149 tests, 0 failures** |
| V-4 | `mvn -B -q test -Dtest=ProjectAccessIntegrationTest,WallcraftFlowIntegrationTest` with main code stashed | **3 failures** (access test + 2 role-matrix rows) |
| V-5 | `mvn -B clean verify`, final tree (`b56cf6f`) | **BUILD SUCCESS, 151 tests, 0 failures, 0 errors.** `ProjectConcurrencyIntegrationTest` 2, `ProjectAccessIntegrationTest` 1, `WallcraftFlowIntegrationTest` 34, architecture 4 + 8 + 2 |
| V-6 | Live probe (rebuilt jar, fresh PostgreSQL 16): phases `setup`, `tps`, `race`, `inputs` | As in §1 and §2. D-01/D-02 still 422 (no regression) |

Not executed:
- frontend build and tests: no frontend file changed;
- load testing of the lock under concurrency;
- the design-module race (not in scope).

## 4. Consequences of S-A the owner should be aware of (not decided here)

These follow directly from "creator only". None of them was resolved by assumption.

| # | Consequence | Why it matters | Possible follow-up (needs a decision) |
|---|---|---|---|
| S-A-1 | **No one else can take over a project**, not even when its creator leaves | Projects of a departed Consultant become unreachable through the application | Option S-C (assignment / reassignment by Admin) |
| S-A-2 | **Admin has no project access.** This is unchanged from before: Admin was never in the project role matrix. The "Admin may read all projects" choice from the authorization draft was **not made**, so nothing was added | Oversight and support access are not available | Owner choice on Admin read access |
| S-A-3 | A project with a null `created_by` is accessible to nobody (fail closed). Projects created through the API always record the creator. Only rows written outside the application could be null | Relevant only to externally migrated or imported data | Data check before go-live |
| S-A-4 | Usernames are the ownership key. Renaming a user in the identity source would orphan their projects | Interacts with the open authentication decision (AUTH-3 / IdP subject ids) | Decide with AUTH |
| S-A-5 | Sequential document and project ids (R-03) remain. They no longer grant access, because the check is by owner, but they are still guessable | Information only (existence is hidden by 404) | A-21 decision |

## 5. Status after Phase 2

| Finding | Before | After |
|---|---|---|
| R-01 | Confirmed, open | **Corrected locally** (`ef3ff0b`) for the project module, scope [b]. Design publish race: open, unverified |
| N-01 / R-03 | Confirmed, open | **Corrected locally** (`b56cf6f`) per C-09 S-A. R-03 id predictability remains (A-21) |

This report does not declare the implementation compliant or production-ready. The developer-readiness and
production-readiness assessments in report 09 are unchanged, apart from the removal of R-01 and N-01 from the
production blocker list. The blockers that remain are the following:

- the OD-Q33 Product Role defects;
- production authentication;
- frontend tests;
- logging;
- MinIO/S3 verification;
- backup and disaster recovery;
- the missing G1, G2 and G3 documents and the open decisions.
