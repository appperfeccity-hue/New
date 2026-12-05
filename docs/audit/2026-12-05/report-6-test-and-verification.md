# Report 6 — Test and Verification Report

| | |
|---|---|
| **Date executed** | 2026-12-05 |
| **Code baseline** | `ccr-37d4b53a-m4czd4` @ `20ba1b1` |
| **Environment** | Cloud sandbox; Java 21, Maven 3.9, Node 22, Docker (started for Testcontainers), PostgreSQL 16 image |

## 1. Executed commands and results

| # | Command | Result |
|---|---|---|
| E-1 | `mvn -B verify` (repository root) | **BUILD SUCCESS.** 146 tests, 0 failures, 0 errors, 0 skipped |
| E-2 | `npm run build` (babylon-core `tsc`, frontend `tsc -b && vite build`) | **Success.** Warning: `Wall3D` chunk 1.11 MB |
| E-3 | `npm test` | babylon-core: **2 files, 15 tests passed**. frontend: **no test files** (`--passWithNoTests`) |
| E-4 | Manual probes against the packaged `backend/target/wallcraft.jar` (dev profile, PostgreSQL 16 container) | See §3 |

Not executed / not available:

| Item | Reason |
|---|---|
| Frontend unit or component tests | None exist (D-10) |
| Linting (Java or TypeScript) | No linter configured |
| API contract tests | No contracts exist (N-03) |
| MinIO / S3 storage path | Not run in this sandbox (as in C-08); filesystem storage used |
| Load, concurrency, security scanning | Not in scope of the available tooling; R-01 not reproduced |

## 2. Backend tests by class (E-1)

| Test class | Tests | Kind |
|---|---|---|
| `architecture.ArchitectureTest` | 4 | Spring Modulith `verify()`, module documentation |
| `architecture.BoundaryRulesTest` | 8 | ArchUnit boundary rules |
| `architecture.PersistenceOwnershipTest` | 2 | Entity ↔ schema ownership |
| `integration.WallcraftFlowIntegrationTest` | 32 | Testcontainers PostgreSQL, MockMvc end-to-end, 25-case role matrix, migrations, TPS PDF text |
| `bomcalculation…BomValidatorTest` (+ nested) | 21 | Unit |
| `bomcalculation…VarianceCalculatorTest` | 1 | Unit |
| `design…PlacementRulesTest` (+ nested) | 16 | Unit |
| `design…GeometryEngineTest` (nested: normal 10, degenerate 6, invalid 8) | 24 | Unit (S3 categories) |
| `design…NoderTest`, `ArcApproximationTest` | 3 + 2 | Unit |
| `design…DxfParserTest` | 7 | Unit |
| `design…ZoneAssociationTest` | 3 | Unit |
| `project…ActualPlacementRulesTest` | 9 | Unit |
| `infrastructure…OwnershipGuardTest` | 3 | Unit |
| `product…ParameterRegistryTest` | 6 | Unit |
| `tps…TpsDocumentAssemblerTest` | 5 | Unit |
| **Total** | **146** | |

## 3. Manual probes (E-4)

| # | Request | Expected | Actual |
|---|---|---|---|
| P-1 | `POST /api/design/designs/DSN-00001/reference-bom/validate` and `PUT …/reference-bom` with `"classification":"FOO"` | 422 | **500** (`IllegalArgumentException: No enum constant …Classification.FOO`) → D-01 |
| P-2 | Same endpoint with `{"lines":[null]}` | 4xx | **500** (`NullPointerException` at `DesignService.java:392`) → D-02 |
| P-3 | Designer `POST /api/product/skus` | 403 | 403 |
| P-4 | Consultant `GET /api/design/designs/DSN-00001` (draft) | 403 | 403 |
| P-5 | Six wrong passwords for `admin`, then the correct one | lockout or delay | 401 ×6, then **200**: no lockout → D-09 |
| P-6 | Response headers | hardening headers | `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Cache-Control: no-store` present |
| P-7 | Missing design name | 422 | 422 `DESIGN_INVALID` (problem format with `code`, `module`, `violations`) |

The probe database and application were stopped and removed after the run. No repository file was changed.

## 4. Test quality assessment

| Concern | Finding |
|---|---|
| Tests validate business rules, not only implementation | Mostly yes: OD-Q33 cases, role matrix, lifecycle states, TPS eligibility, ownership |
| **Test that passes despite incorrect behaviour** | `BomValidatorTest.anchoredPrimaryChildItemsDoNotCountAsOwningPrimaries` (line 130) asserts the F-12 defect |
| Missing negative tests | No malformed-input tests (unknown enum, null elements, oversized lists) → D-01/D-02 went undetected |
| Modules thin on tests | product (1 unit class; SKU rules only via integration), security (0 unit; role matrix via integration), project (1 unit class) |
| Concurrency | None (R-01) |
| Frontend | None (D-10) |
| Mocks vs integration | Appropriate: pure rule classes unit-tested; flows verified against real PostgreSQL |
| Flakiness | None observed in this run; an earlier session failure was caused by the Docker daemon stopping, not by tests |
| Boundary bypass in tests | `design/internal/storageprobe/DesignStorageProbe` is a test helper inside the design package, used only for storage-ownership testing; acceptable |
| Babylon | 15 tests with NullEngine, including a boundary test that rejects business vocabulary |
