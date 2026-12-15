# 07 — Test and Verification Results

| | |
|---|---|
| **Date executed** | 2026-12-05 |
| **Environment** | Cloud sandbox: Java 21, Maven 3.9, Node 22, Docker daemon started in the sandbox, `postgres:16-alpine` |
| **Rule applied** | Only commands actually run are reported as executed. Everything else is listed in §3 as not executed |

## 1. Executed commands

| # | When | Command | Result |
|---|---|---|---|
| T-1 | Baseline, HEAD `e3332b9` | `mvn -B verify` | **BUILD SUCCESS. 146 tests, 0 failures, 0 errors, 0 skipped.** Exit 0 |
| T-2 | Baseline | `npm run build` | Exit 0; `Wall3D` chunk-size warning |
| T-3 | Baseline | `npm test` | babylon-core 15/15 passed; frontend: no test files (exit 0) |
| T-4 | Baseline | Baseline jar + PostgreSQL 16, `evidence/live-probe.py` phases `setup`, `inputs`, `tps`, `race` | D-01/D-02: 9 × **500**. TPS/project cross-Consultant: 5 × **200**. R-01: **confirmed** (report 01 §2) |
| T-5 | After fix (working tree) | `mvn -B verify` | **BUILD SUCCESS. 147 tests, 0 failures, 0 errors, 0 skipped.** Exit 0. `WallcraftFlowIntegrationTest` 33 tests (was 32) |
| T-6 | Fix reverted in main code only (`git stash push -- backend/src/main`), new tests kept | `mvn -B -q test -Dtest=WallcraftFlowIntegrationTest` | **Exit 1: 33 tests, 2 errors.** `designToProjectToTps` and `malformedReferenceBomRequestsAreRejectedWithoutServerError` fail with `IllegalArgumentException: No enum constant …Classification.FOO`, so the tests detect D-01 on the unfixed code. The stash was then restored |
| T-7 | After fix | Rebuilt jar + fresh PostgreSQL 16, `live-probe.py` phases `setup`, `inputs` | All 9 malformed requests: **422** with `code`/`module`/`violations`. Valid line: 200. `{}` body: 200 (O-1, unchanged) |

Architecture tests are included in T-1 and T-5 (`ArchitectureTest` 4, `BoundaryRulesTest` 8,
`PersistenceOwnershipTest` 2) and passed. `ApplicationModules.verify()` passes after the change. No module
dependency was added: the guard uses only the `bomcalculation.api` enum that both modules already import.

## 2. Tests added

| Test | Type | Asserts |
|---|---|---|
| `WallcraftFlowIntegrationTest.malformedReferenceBomRequestsAreRejectedWithoutServerError` | Integration (Testcontainers PostgreSQL, MockMvc, real security) | Reference BOM validate and save with 4 malformed bodies: 8 × 422, `REFERENCE_BOM_INVALID`, `design`, violations. Stored BOM unchanged. Valid input and a null classification still accepted |
| D-01/D-02 block in `WallcraftFlowIntegrationTest.designToProjectToTps` | Integration | Actual BOM preview and save with the same 4 bodies: 8 × 422, `ACTUAL_BOM_INVALID`, `project`. State PREPARED and BOM unchanged |

## 3. Not executed

| Item | Reason |
|---|---|
| Frontend unit or component tests | None exist (D-10) |
| Lint (Java or TypeScript) | No linter configured |
| `npm run build` / `npm test` after the fix | **Not re-run**: the fix changed backend files only (`git show --stat ed86972`). The baseline results T-2/T-3 apply to an unchanged frontend |
| Automated concurrency test (R-01) | Not authorized. R-01 is demonstrated by the live probe only |
| Automated data-level authorization test (N-01) | Rule undecided (C-09). Live probe only |
| Re-run of the `tps` and `race` probes on the fixed build | Those defects were not corrected, so a re-run would show nothing new |
| Index migration verification | The migration is proposed, not applied |
| MinIO/S3 path, load, security scanning, backup/restore | Not in scope of Phase 1 tooling |
| Malformed input on other endpoints (oversized lists, extreme numbers, null elements in `entityIds`) | Not probed; recorded as a remaining risk |

## 4. Verification conclusion

- D-01 and D-02 are corrected in local commit `ed86972`. The evidence is T-5, T-6 and T-7. The commit is not pushed.
- R-01 and N-01 are confirmed defects. They remain open.
