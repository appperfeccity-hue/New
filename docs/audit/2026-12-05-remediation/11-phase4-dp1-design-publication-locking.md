# 11 — Phase 4: Design Publication Integrity (DP-1), proposed report

| | |
|---|---|
| **Date** | 2026-12-05 |
| **Branch** | `ccr-37d4b53a-m4czd4` |
| **Baseline** | `dbe6798` (= origin at start of Phase 4) |
| **Code commit** | `4e3f9f7` DP-1 (code + tests); `0cf72d0` RC-4 correction (P4-2, §8.1) |
| **Pushed** | Yes. `4e3f9f7`…`ab53b92` pushed under P4-1B (authorized 2026-12-05); `0cf72d0` pushed under R-2 (2026-12-05) |
| **Status of this report** | Proposed, for owner review. Owner decision 2026-12-05: DP-1 accepted with two documented test limitations (P4-1A, §10). Push authorized and done (P4-1B). RC-4 correction authorized (P4-2) and implemented in `0cf72d0` (§8.1). No other decision closed. |

This report does **not** declare the implementation compliant or production-ready.

## 1. Authorization and scope

Authorized: DP-1, the design-row locking approach. Edits and lifecycle transitions take the Design row lock before
checking editability, and publication takes the same lock before validating and publishing.

Not authorized, and not done:
- immutable snapshots (DP-SNAP), publication versions, historical reference repair (DP-DATA);
- project migration or repair, project source-reference governance;
- optimistic locking / If-Match, CC-3, TPS, Product Role, authentication / account lifecycle;
- index migration, frontend.

DP-SNAP and DP-DATA stay **OPEN**.

## 2. Root cause (from the Phase 3 investigation)

| # | Cause | Effect observed live before DP-1 |
|---|---|---|
| RC-1 | No lock shared by edits and publication. Both read the design, check status, then write | Publication validated one state and published another; an edit committed after publication |
| RC-2 | `DesignTemplate` has neither `@Version` nor `@DynamicUpdate`, so a stale entity rewrites the whole row on flush | An edit that started before publication reverted the design to `DRAFT` / no reference / count 0 after publication had committed. A later publication then issued the same reference (`…-P1`) for different content |
| RC-3 | Published content is not a snapshot; consumers read live rows guarded by status | Any write that lands after publication changes the published content (addressed by DP-1 only so far as writes can no longer land; snapshots are DP-SNAP) |
| RC-4 | `@Modifying(clearAutomatically = true)` bulk deletes detach managed entities, so later in-memory changes are not saved | See §8. Not part of DP-1; corrected separately in `0cf72d0` (P4-2, §8.1) |

## 3. Changed files (`4e3f9f7`)

| File | Change |
|---|---|
| `backend/src/main/java/com/perfeccity/wallcraft/design/internal/persistence/DesignTemplateRepository.java` | `findByIdForUpdate`: `@Lock(PESSIMISTIC_WRITE)` JPQL load, i.e. `SELECT … FOR UPDATE` |
| `backend/src/main/java/com/perfeccity/wallcraft/design/internal/service/DesignService.java` | `getForUpdate`; `editable()` loads under the lock; `publish`, `unpublish`, `delete` load under the lock |
| `backend/src/test/java/com/perfeccity/wallcraft/integration/FlowFixtures.java` | `publishableDraft()` extracted from `publishedDesign()` (same content, not published) |
| `backend/src/test/java/com/perfeccity/wallcraft/integration/DesignPublicationConcurrencyIntegrationTest.java` | New: 9 deterministic PostgreSQL race tests |

No schema change and no migration. No other module touched. `@DynamicUpdate` was not used.

## 4. Locking and transaction strategy

- `DesignService` is `@Transactional` at class level, so each request is one transaction. The row lock is taken by
  the first statement of every mutating method and is held until commit or rollback.
- **Lock coverage.** Every path that writes design-owned data starts by taking the lock:
  - through `editable()`: rename/update, resize, DXF upload, geometry processing, placement create/update/delete
    (SKU replacement is an update), Reference BOM save;
  - through `getForUpdate()`: publish, unpublish, delete.
  - `create` inserts a new row and needs no lock.
  - No other module writes design tables (checked: no repository `save` outside `DesignService`).
- **Order.** Lock first, then the editability or status check, then validation, then the write. A waiting request
  re-reads the row after the lock is granted (`FOR UPDATE` returns the latest committed version under READ
  COMMITTED), so it sees `PUBLISHED` and is refused.
- **Deadlock.** Every path takes the design row before any child-table write, so there is one lock order.
  Project-side reads of the design take no lock.
- **Interaction with RC-4.** `clearAutomatically` detaches the loaded design, but the database row lock is
  transaction-scoped and remains held to commit. RC-4 does not weaken DP-1.

## 5. Test evidence

### 5.1 New tests: `DesignPublicationConcurrencyIntegrationTest`

**Technique.** A separate JDBC session holds a table lock:
- `EXCLUSIVE` blocks writes but allows reads; it freezes an edit after its editability check.
- `ACCESS EXCLUSIVE` blocks reads too; it freezes publication mid-validation.

The test waits on `pg_stat_activity` until the first request is blocked. It then sends the second request, waits
until that one is blocked or finished, and releases the lock. Ids needed by an edit are resolved before the race, so
the racing call is a single write request. A first version read inside the racing call; that read blocked on the
held lock and could pass for the wrong reason. It was corrected before the pre-fix run.

Each test checks:
- final status, publication reference and publication count;
- published content against the publication response;
- the HTTP status and problem code of rejected requests;
- where a project consumes the publication: `sourcePublicationReference`, the copied BOM and `sourceStillPublished`.

| Required scenario | Test | Ordering | After DP-1 | Pre-fix code |
|---|---|---|---|---|
| Reference BOM save vs publication | `referenceBomSaveThatStartedFirstIsTheContentThatGetsValidatedAndPublished` | Edit first | PASS: publish 200 with the edited BOM (999/99), P1, count 1; project copies 999/99 from P1; late save 409; `sourceStillPublished=true` | **FAIL** (stored content ≠ published response) |
| | `referenceBomSaveArrivingDuringPublicationIsRejected` | Publication first | PASS: save 409 `DESIGN_PUBLISHED`, BOM unchanged | **FAIL** (save 200, design reverted to DRAFT) |
| Placement creation vs publication | `placementCreationThatStartedFirstIsPublishedAndThePublicationIsNotReverted` | Edit first | PASS: published with the new OPTION placement, P1, count 1; republish 409 `ALREADY_PUBLISHED`; `sourceStillPublished=true` | **FAIL** (final `DRAFT`) |
| | `placementCreationArrivingDuringPublicationIsRejected` | Publication first | PASS: 409, placements unchanged | **FAIL** (201) |
| Placement deletion vs publication | `placementDeletionThatStartedFirstIsSeenByPublicationValidation` | Edit first | PASS: publish 422 `PUBLICATION_BLOCKED` (Zone without Primary); DRAFT, count 0, no reference | **FAIL** (publish 200 with an invalid design) |
| Placement update / SKU replacement vs publication | `placementSkuReplacementArrivingDuringPublicationIsRejected` | Publication first | PASS: 409, placement unchanged | **FAIL** (200) |
| | `placementSkuReplacementThatStartedFirstIsTheContentThatGetsPublished` | Edit first | PASS: published with the replacement SKU | **PASS — does not discriminate.** A valid SKU swap cannot make publication fail, and its full-row write happens to carry the same status. **Not claimed as regression coverage.** |
| Design rename vs publication | `renameArrivingDuringPublicationIsRejected` | Publication first | PASS: 409, name unchanged, P1 intact | **FAIL** (rename 200) |
| Concurrent publication requests | `concurrentPublicationRequestsPublishExactlyOnce` | Both publish | PASS: one 200 (P1) and one 409 `ALREADY_PUBLISHED`, count 1; unpublish and republish issues P2, never P1 again | **FAIL** (both 200) |

**Rename, edit first: not tested.** A rename writes only `design_template`, so no table lock can stop it after its
editability check without also blocking the row lock itself. No deterministic edit-first rename test exists. The live
probe `renameA` (§5.3) shows the race resolving to one consistent outcome, but the order is not controlled. It is
reported as evidence, not as regression coverage.

### 5.2 Commands and counts

| Command | Result |
|---|---|
| `mvn -B -q test -pl backend -Dtest=DesignPublicationConcurrencyIntegrationTest` (working tree with DP-1) | 9 tests, 0 failures, 0 errors |
| Same command in a `git archive dbe6798` tree with only the two test files copied in (main code pre-fix) | 9 tests, **8 failures**, 0 errors (the SKU edit-first test passes, see above) |
| `mvn -B clean verify` (working tree = `4e3f9f7`) | **160 tests, 0 failures, 0 errors, 0 skipped. BUILD SUCCESS** |

`clean verify` includes:
- `ArchitectureTest` 4, which covers Modulith verification and documentation generation;
- `BoundaryRulesTest` 8 and `PersistenceOwnershipTest` 2;
- the existing protections, all passing:
  - D-01/D-02 (`WallcraftFlowIntegrationTest` 34);
  - R-01 (`ProjectConcurrencyIntegrationTest` 2);
  - N-01 (`ProjectAccessIntegrationTest` 1 and the role-matrix rows).

The previous baseline was 151; the difference is the 9 new tests.

Not run in this phase: frontend `npm` build and tests. No frontend file was changed.

### 5.3 Live probes: rebuilt jar against fresh PostgreSQL 16

**Setup.**
- Database: `postgres:16-alpine`, created fresh.
- Application: `java -jar backend/target/wallcraft.jar` from the `clean verify` build, `dev` profile, port 18080.
- Script: `evidence/phase4-probe.py`, one design per scenario. "Waiting 2" means both requests were waiting on locks
  at once.

| Scenario | Ordering forced | Result |
|---|---|---|
| `bomA` | BOM save first (`EXCLUSIVE reference_bom_line`) | Publish waited (waiting 2). Save 200, then publish 200 `DSN-00001-P1`. DB `PUBLISHED`/P1/1, BOM 999/99. A project from P1 copied 999/99; `sourceStillPublished=True` |
| `bomB` | Publish first (`ACCESS EXCLUSIVE placement`) | Publish 200 P1; save **409 `DESIGN_PUBLISHED`**; BOM 24/2/6 unchanged |
| `addA` | Add placement first | Add 201, then publish 200 P1. Project from P1; republish 409 `ALREADY_PUBLISHED`. Final `PUBLISHED`/P1/1; `sourceStillPublished=True` |
| `addB` | Publish first | Publish 200; add **409** |
| `deleteA` | Delete placement first | Delete 200, then publish **422 `PUBLICATION_BLOCKED`**. Final `DRAFT`/null/0, Z3 Primary 0 |
| `updateB` | Publish first | Publish 200; SKU replacement **409** |
| `renameB` | Publish first | Publish 200; rename **409**; name unchanged |
| `renameA` | `EXCLUSIVE design_template` (Phase 3 A3 setup) | Both requests waited on the table lock; the row-lock order after release is not controlled. Publish 200 P1, rename 409. Final `PUBLISHED`/P1/1. The Phase 3 outcome (publication lost, final `DRAFT`) did not occur |
| `pubpub` | Two publishes | One 200 P1, one 409 `ALREADY_PUBLISHED`; count 1 |

## 6. Behaviour before and after

| Situation | Before DP-1 (Phase 3, live) | After DP-1 |
|---|---|---|
| Edit started, publication arrives | Publication validated the old state and returned 200; the edit then landed in published content, or reverted the publication to DRAFT | Publication waits, then validates and publishes the edited state, or refuses it (422) if the edit made it unpublishable |
| Publication started, edit arrives | Edit returned 200 and changed or reverted published content | Edit waits, sees PUBLISHED, gets 409 `DESIGN_PUBLISHED`; published content unchanged |
| Two publications | Both 200 | One 200, one 409 `ALREADY_PUBLISHED` |
| Publication reference reuse | `DSN-00005-P1` issued twice for different content after a revert | Not reproducible in any tested ordering; count only increases on a committed publication |

## 7. Architecture compliance

- **Authorities.** The three business authorities are unchanged. The change is internal to the design module
  (`design.internal`); no API, event or cross-module dependency was added.
- **BOMs.** The two BOMs and the non-owning BOM Calculation capability are unchanged. TPS is unchanged and owns no
  Project Truth.
- **OD-Q33.** Unchanged and still FROZEN. The placement-deletion test relies on its existing enforcement at
  publication.
- **Modulith.** Verification passes (`ArchitectureTest`, `BoundaryRulesTest`, `PersistenceOwnershipTest`).

## 8. RC-4: investigation in the design and project modules (report only, not changed)

> **Update 2026-12-05.** The correction was authorized afterwards (P4-2) and implemented in `0cf72d0`; see §8.1. The text below records the investigation as it stood when this report was written.

Instruction: investigate, report separately, request authorization. **No code was changed for RC-4.**

**Mechanism.** These bulk deletes run with `flushAutomatically = true, clearAutomatically = true`:
- `ReferenceBomLineRepository.deleteAllForDesign`;
- `ReferenceBomLineRepository.deleteAllForLayout`;
- `ActualBomLineRepository.deleteAllForProject`.

Clearing the persistence context detaches every entity loaded earlier in the transaction. Changes made to those
entities afterwards are never flushed.

Results: identical with the DP-1 jar and the pre-DP-1 (Phase 2) jar, so RC-4 is **pre-existing and independent of
DP-1**.

| # | Path | Detached entity | Lost change | Live result |
|---|---|---|---|---|
| RC-4a | Design `saveReferenceBom` | `DesignTemplate` | `touch()` → `updated_at` | `updated_at` unchanged after a successful save. Confirmed |
| RC-4b | Design `resize` with `confirmReset` on a layout with Zones (via `resetGeometry` → `deleteAllForLayout`) | `Layout`, `DesignTemplate` | `clearGeometry()`, `resize()`, `touch()` | **200**. Zones, placements and Layout BOM lines deleted, but the layout row still says 4000 × 2800 and `VALIDATED`. The resize is lost and the geometry status contradicts the data. Confirmed |
| RC-4c | Design `processGeometry` with `confirmReset` (re-processing) | `Layout`, `DesignTemplate` | `clearGeometry()`, `recordValidatedGeometry()`, `touch()` | **200**. 2 new Zones, but the layout keeps the old fingerprint, input and stats of the 3-Zone geometry. Confirmed |
| RC-4d | Project `saveActualBom`, `copyReferenceBom` (`copyReferenceBomInto`) | `ProjectConfiguration` | `touch()` → `updated_at` | `updated_at` unchanged after a successful Actual BOM save. Confirmed for `saveActualBom`; `copyReferenceBom` uses the same sequence (by reading, not probed separately) |

**Assessment.**
- RC-4b and RC-4c are data-integrity defects in design truth: the layout's geometry record disagrees with its Zones.
  A design in that state shows blockers ("Layout A has no Zones") and cannot be published while empty. After RC-4c it
  can be published with a geometry record that does not describe its Zones.
- RC-4a and RC-4d lose only the modification timestamp. Project lists are ordered by `updated_at`.

**Possible correction, for authorization.** Options:
- remove `clearAutomatically` from the three repositories, keeping `flushAutomatically`; or
- re-load or merge the affected entities after the bulk delete.

Both touch two modules (design and project), so this is outside DP-1.

Separate owner questions, not assumed here:
- **Repair of existing rows.** Do layouts already in the RC-4b/RC-4c state need repair? This is a data question and
  would fall under the same governance as DP-DATA.
- **Regression tests.** Tests for RC-4 would need authorization together with the fix.

### 8.1 Correction (P4-2), added 2026-12-05

Authorization: owner instruction 2026-12-05, "Authorize RC-4 correction with regression tests" (P4-2).
Commit: `0cf72d0`, pushed under R-2.

| File | Change |
|---|---|
| `backend/src/main/java/com/perfeccity/wallcraft/design/internal/persistence/ReferenceBomLineRepository.java` | `deleteAllForDesign`, `deleteAllForLayout`: `@Modifying(flushAutomatically = true, clearAutomatically = true)` → `@Modifying(flushAutomatically = true)` |
| `backend/src/main/java/com/perfeccity/wallcraft/project/internal/persistence/ActualBomLineRepository.java` | `deleteAllForProject`: same change |
| `backend/src/test/java/com/perfeccity/wallcraft/integration/BulkDeletePersistenceIntegrationTest.java` | New. 5 integration tests (Testcontainers PostgreSQL), one per RC-4 path, asserting on the database rows rather than the HTTP response |

The first option in §8 was taken: remove `clearAutomatically` and keep `flushAutomatically`.

Test evidence:
- Before the fix (`ab53b92` with the new tests): 5 of 5 failed, each on its own defect, e.g. `expected: 5000 but was: 4000` (RC-4b), unchanged fingerprint (RC-4c), unchanged `updated_at` (RC-4a, RC-4d).
- After the fix: `mvn -B clean verify`, 165 tests, 0 failures, 0 errors, 0 skipped. Two separate runs.
- RC-4d `copyReferenceBom`, previously established only by reading (§8), is now covered by a test that failed before the fix.
- Frontend not run (backend-only change).

Limitations:
- The RC-4a/RC-4d assertions compare `updated_at` with "strictly after". They would fail spuriously if setup and save fell within one timestamp tick. Not observed.
- Without clearing, an entity of the deleted type loaded earlier in the same transaction would stay managed after its row was deleted. **Call-site analysis (by reading the code at `0cf72d0`):** none of the four call paths loads such an entity before its bulk delete.
  - `DesignService.resetGeometry` (via `resize`, `processGeometry`): Placements and BOM lines are only counted, not loaded. Zones are deleted through JPA; Placements go by database cascade, but none were loaded.
  - `DesignService.saveReferenceBom`: no `ReferenceBomLine` entities loaded.
  - `ProjectService.copyReferenceBomInto` and `saveActualBom`: no `ActualBomLine` entities loaded. The design-side Reference BOM views are a different entity and table.

  This is evidence by reading, not a test. A future change that loads such entities first would reintroduce the exposure (RL-2).
- Existing rows already in the RC-4b/RC-4c state are not inspected or repaired (P4-3, OPEN).

**Documented limitations (accepted with P4-2).** Owner decision 2026-12-05: option B, "accept with documented limitations".

| # | Limitation | Consequence |
|---|---|---|
| RL-1 | The RC-4a/RC-4d assertions compare `updated_at` with "strictly after". They would fail spuriously if setup and save fell within one database timestamp tick. Not observed in the two post-fix runs. | A theoretical flaky-test risk. The failure direction is a spurious failure, not a false pass. |
| RL-2 | The stale-entity safety above rests on code reading at `0cf72d0`. No test guards against a future change that loads BOM lines or Placements before one of these deletes in the same transaction. | Such a change would not be detected. |

Closing RL-1 or RL-2 needs separate authorization, because it changes tests.

This section does not declare the implementation compliant or production-ready.

## 9. Remaining risks (not addressed by DP-1)

1. **No snapshot (DP-SNAP, OPEN).** Published content is still the live rows. DP-1 stops writes while PUBLISHED, but
   unpublish-edit-republish changes what an older reference's rows contain. Projects keep their copied BOM, but any
   live read of an older publication's design rows shows current content.
2. **Historical data (DP-DATA, OPEN).** Data written before DP-1 may already hold reused references or published
   content that differs from what was validated. Nothing was inspected or repaired.
3. **Product side.** SKU retirement or changes in the product module during publication are not covered by the design
   lock (ADR AB-01 territory).
4. **Project creation.** It reads the design under READ COMMITTED without a lock. It sees either the committed
   pre-publication or the committed post-publication state, never a partial one. The status check (`published`) and
   the BOM copy (`referenceBom(designId, reference)`) are two reads. By reading the code, the copy re-checks that the
   same reference is still published, so an unpublish committing between the reads ends in 409
   `SOURCE_UNAVAILABLE`, not in a mixed copy. Not tested.
5. **No lock timeout.** A long-running request on a design blocks other writers to that design without limit.
   Operationally small (single-design scope), but there is no `lock_timeout` setting.
6. **RC-4** (§8): code defect corrected in `0cf72d0` (§8.1). Existing rows already in the RC-4b/RC-4c state remain unexamined (P4-3, OPEN).
7. **Rename, edit-first ordering.** Not covered by a deterministic test (§5.1).

## 10. Owner decisions requested

| # | Decision | Status |
|---|---|---|
| P4-1A | Accept DP-1 as implemented in `4e3f9f7` | **ACCEPTED 2026-12-05, with documented limitations L-1 and L-2 below** |
| P4-1B | Authorize the push of the local commits | AUTHORIZED 2026-12-05 ("Authorize push of all seven commits"); pushed |
| P4-2 | RC-4 correction (§8): authorize the fix in the design and project modules, with tests | AUTHORIZED 2026-12-05 ("Authorize RC-4 correction with regression tests"); implemented in `0cf72d0`; committed (R-1) and pushed (R-2). **ACCEPTED 2026-12-05, with documented limitations RL-1 and RL-2 (§8.1)** |
| P4-3 | RC-4b/RC-4c existing data: inspect and/or repair? | OPEN (with DP-DATA) |
| DP-SNAP | Immutable publication snapshots / publication versions | OPEN, unchanged |
| DP-DATA | Historical reference and publication-content repair | OPEN, unchanged |
| P4-4 | Lock wait timeout policy | OPEN |

**Documented limitations of DP-1 regression coverage (accepted with P4-1A).** Owner instruction: "Accept DP-1 with the two test gaps as documented limitations".

| # | Limitation | Consequence |
|---|---|---|
| L-1 | `placementSkuReplacementThatStartedFirstIsTheContentThatGetsPublished` passes on both the pre-fix and the fixed code. It does not demonstrate the original defect for the SKU-replacement, edit-first ordering (§5.1). | This ordering is not regression-protected. The test remains as a behavioural check only. |
| L-2 | No deterministic edit-first rename test exists. A rename writes only `design_template`, so no table lock can hold it after its editability check (§5.1). The live probe `renameA` is evidence, not coverage. | This ordering is not regression-protected. |

DP-1 is therefore not claimed to have complete concurrency regression coverage. Closing L-1 or L-2 needs separate authorization, because it changes tests and possibly test-database objects.

No stop condition from the Phase 4 instruction was triggered for DP-1 itself:
- DP-1 serializes every tested ordering;
- no new business rule, migration, data repair or architectural change was needed.

RC-4 was reported instead of fixed within Phase 4. It was corrected afterwards under P4-2 (§8.1).
