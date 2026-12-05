# Report 2 — Application Structure Audit

| | |
|---|---|
| **Audit date** | 2026-12-05 |
| **Code baseline** | `ccr-37d4b53a-m4czd4` @ `20ba1b1` |
| **Reference** | G4 v1.0 (Approved) §2, §3, §11, §12, §15, §16, §19 |

## 1. Inventory (measured)

### 1.1 Backend (`backend/`, one Maven module, Spring Boot 3.5.16, Spring Modulith 1.4.14, Java 21)

| Module | Classification (G4 §2) | Main classes | Lines | Test classes |
|---|---|---|---|---|
| product | Business authority (Admin, Product Truth) | 29 | 1 421 | 1 |
| design | Business authority (Designer, Design Truth) | 43 | 3 546 | 7 (+1 test helper) |
| project | Business authority (Consultant, Project Truth) | 30 | 2 073 | 1 |
| bomcalculation | Shared capability, no authority | 9 | 425 | 2 |
| tps | Shared capability, no authority | 11 | 509 | 1 |
| security | Technical | 11 | 300 | 0 (covered by integration role matrix) |
| infrastructure | Technical | 15 | 658 | 1 |
| cross-cutting tests | `architecture/` (3), `integration/` (2) | — | — | 5 |

Other: Flyway V1–V6 (one schema per module) + dev-only V100 sample data; `application.yml`, `application-dev.yml`;
OpenPDF renderer; filesystem / S3 object storage; Docker files in `docker/`.

### 1.2 Frontend and 3D

| Part | Structure |
|---|---|
| `frontend/src/app` | `App`, `AppShell`, `Login`, `main`, `auth/AuthContext` |
| `frontend/src/modules/product` | `sku-master`, `sku-editor`, `mini-plm` (README only) |
| `frontend/src/modules/design` | `designer-canvas` (+ `DxfPreview`), `design-library`, `mini-cad` (README only) |
| `frontend/src/modules/project` | `consultant-canvas`, `project-configuration`, `actual-bom` (README only), `tps` |
| `frontend/src/shared` | `api/client.ts`, `components/*` (incl. `BomEditor`, `Wall3D`, `Wall3DLazy`), `types/api.ts` |
| `babylon/babylon-core` | Stateless rendering primitives; 15 vitest tests (NullEngine) |

## 2. Expected vs actual modules

| G4 expects | Actual | Result |
|---|---|---|
| product, design, project (exactly three authorities) | Present; no fourth authority | PASS |
| bomcalculation, tps (no authority) | Present; no repositories in bomcalculation; tps owns only its document artefacts | PASS |
| security, infrastructure (technical, no business data) | security owns `security.app_user` only; infrastructure owns no table | PASS |
| Shared Babylon foundation | `babylon/babylon-core` | PASS |
| Three isolated 3D environments (Product, Design, Project) | One shared `Wall3D` for Design and Project; Product 3D absent | **FAIL** (F-07, D-12) |
| Extra modules | None | PASS |

## 3. Dependency graph: declared vs actual

Declared (`package-info.java`, `allowedDependencies`) and actual (recomputed from every `com.perfeccity.wallcraft.*`
reference in `src/main/java`, imports and fully qualified names):

| Module | Allowed (G4 §11.1) | Actually used | Non-API references |
|---|---|---|---|
| product | infrastructure | infrastructure::api | 0 |
| design | product, bomcalculation, infrastructure | product::api, bomcalculation::api, infrastructure::api | 0 |
| project | product, design, bomcalculation, tps, infrastructure | product::api, design::api, bomcalculation::api, tps::api | 0 |
| bomcalculation | (infrastructure if needed) | none | 0 |
| tps | infrastructure | infrastructure::api | 0 |
| security | none | none | 0 |
| infrastructure | none | none | 0 |

- **No unauthorized dependency. No circular dependency.** All G4 §11.3 prohibited dependencies are absent.
- `ApplicationModules.verify()` (ArchitectureTest) passed on 2026-12-05.
- Named interfaces: each module's `api` package is the only exposed interface (`@NamedInterface("api")`).
- Security is applied centrally (`AccessRules`); no business module references security code.

## 4. Public API boundaries (G4 §12.2, §12.3)

| Rule | Evidence | Result |
|---|---|---|
| Immutable DTOs across modules | All `api` types are records or interfaces; collections copied (`Set.copyOf`, `List.copyOf`) in compact constructors | PASS |
| No JPA entities exposed | No `jakarta.persistence` import in any `api` package; no controller returns an entity type | PASS |
| Repositories internal | All repositories under `*/internal/persistence`; `BoundaryRulesTest` | PASS |
| No cross-module modification of authoritative data | `ProductQueryApi`, `PublishedDesignApi`, `ReferenceBomApi`, `ProjectQueryApi` are read-only; `TpsGenerationApi.generate` writes only TPS artefacts | PASS |
| Commands validated by the owning module | Yes for handled paths; **D-01/D-02**: unvalidated enum/null input reaches conversion code | PARTIAL |
| Events do not bypass ownership | No application events are used (`spring.modulith.events.jdbc.enabled=false`) | PASS |

## 5. Package-level observations

| Observation | Assessment |
|---|---|
| Controllers in `*/internal/web` | Not named in G4 §3. Recorded earlier as REQUIRES APPROVAL (architecture confirmation). Not a boundary violation. |
| `DesignService` 531 lines, `ProjectService` 453 lines | Large application services with several responsibilities (geometry orchestration, placements, BOM, publication). Readable; candidates for splitting by capability **only if** they keep growing. No action required now. |
| Rules kept in pure classes (`PlacementRules`, `BomValidator`, `VarianceCalculator`, `GeometryEngine`) | Good separation; easy unit testing |
| Infrastructure mixed with business logic | Not found. Storage and PDF behind `infrastructure::api`; `OwnershipGuard` enforces storage prefixes |
| Dead or unused code | `ProjectQueryApi` (no consumer), `listActiveProducts()` (no caller), unused validation starter (D-14); README-only placeholders `mini-plm`, `mini-cad`, `actual-bom` |
| Duplicate logic | Placement-count rules exist twice (`PlacementRules` in design, `ActualPlacementRules` in project). This is a consequence of module isolation (project may not use design internals). Acceptable; both must change together for F-13. |

## 6. Recommended corrections (structure only)

| # | Correction | Priority |
|---|---|---|
| S-1 | Decide C-10 (Product 3D, three isolated environments) and implement | P1 (after scope decision) |
| S-2 | Confirm or relocate `internal/web` controller packages | P2 (architecture confirmation) |
| S-3 | Remove unused API members only if G2 does not require them | P3 |

No restructuring is recommended beyond these.
