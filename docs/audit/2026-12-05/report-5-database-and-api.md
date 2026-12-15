# Report 5 — Database and API Audit

| | |
|---|---|
| **Audit date** | 2026-12-05 |
| **Code baseline** | `ccr-37d4b53a-m4czd4` @ `20ba1b1` |
| **References** | G4 §13 (database ownership), §14 (object storage), §12.3 (API contracts); L3 §10 |

## 1. Schema and migration inventory

| Migration | Schema | Tables | FKs | CHECKs | Triggers | Indexes | Notes |
|---|---|---|---|---|---|---|---|
| V1 | security | 1 | 0 | 1 | 0 | 0 | `app_user` |
| V2 | product | 6 | 5 | 3 | 2 | 0 | identity immutability and no-delete triggers (BR-22, BR-87a/b) |
| V3 | design | 5 | 6 | 9 | 0 | 0 | 6 × `ON DELETE CASCADE` within design |
| V4 | project | 7 | 6 | 6 | 0 | 0 | 5 × `ON DELETE CASCADE` within project |
| V5 | tps | 1 | 0 | 0 | 0 | 0 | `tps_document` |
| V6 | tps | 0 | 0 | 0 | 0 | 0 | drops duplicated project association (C-01) |
| V100 | product | — | — | — | — | — | **dev profile only** (`application-dev.yml`) |

Verified by execution: Flyway applied V1–V6 on PostgreSQL 16 (Testcontainers, 2026-12-05) and V1–V6 + V100 in the
manual probe run; `ddl-auto: validate` passed against all entities.

## 2. Ownership (G4 §13.2, §13.3)

| Rule | Evidence | Result |
|---|---|---|
| Each module owns its tables (one schema each) | `PersistenceOwnershipTest` (entity ↔ schema); migrations per schema | PASS |
| No cross-schema foreign keys | All FKs reference tables in the same schema; design → product and project → design references are by value (`sku_id`, `source_*_id`) | PASS |
| Cross-module writes prohibited | No native SQL against another schema (only `nextval` on own sequences: `DesignTemplateRepository.java:16`, `ProjectConfigurationRepository.java:13`, `TpsDocumentRepository.java:8`) | PASS |
| JPA entities not shared | Entities only in owning `internal` packages | PASS |
| Two BOMs only | `design.reference_bom_line`, `project.actual_bom_line`; bomcalculation has no table | PASS |
| TPS holds no Project Truth | V6 removed `request_subject_id`, `protection_reference`; association in `project.project_tps_document` | PASS |
| Object storage ownership (G4 §14) | `OwnershipGuard` prefixes per owner; `OwnershipGuardTest` | PASS |

## 3. Schema problems

| # | Problem | Severity | Evidence |
|---|---|---|---|
| DB-1 | No secondary indexes on FK / filter columns | Medium | D-08 |
| DB-2 | Protected Actual BOM immutability enforced only in the service (`ProjectService.preparing`), not in the database | Low | No trigger on `project.actual_bom_line`; the product schema shows the trigger pattern exists |
| DB-3 | No optimistic-locking column on aggregates (`project_configuration`, `design_template`, `sku`) | Medium (risk R-01) | No `@Version` / version column |
| DB-4 | Product Role absent | High (D-05) | V2 |
| DB-5 | Default DB password fallback in `application.yml:7` | Low | Should fail fast outside dev |

No unnecessary columns or derived values stored were found after C-01 and C-04. Retirement instead of deletion for
SKUs is enforced in the database.

## 4. API contract audit

| Rule (G4 §12.3) | Evidence | Result |
|---|---|---|
| 1. Only necessary interfaces exposed | Small `api` packages; two unused members (D-14) | PASS (minor) |
| 2. Immutable DTOs | Records with copied collections | PASS |
| 3. No JPA entities across modules | None found | PASS |
| 4. No internal repositories exposed | None found | PASS |
| 5. No direct modification of another module's data | Read-only APIs; TPS write limited to TPS artefacts | PASS |
| 6. Commands validated in the owning module | **D-01, D-02** (500 on malformed input) | **FAIL** |
| 7. Explicit request/response contracts | Java records per endpoint; no OpenAPI; frontend types hand-written (`shared/types/api.ts`, 320 lines); no contract test | PARTIAL (N-03, C-15; G2 signatures not supplied) |
| 8–9. Events | None used | PASS |

### REST surface (measured)

| Namespace | Roles (`AccessRules`) | Endpoints |
|---|---|---|
| `/api/product/**` | read: Admin, Designer, Consultant; write: Admin | SKUs, masters, image |
| `/api/design/**` | Designer; published library read: Designer, Consultant | designs, layouts, DXF, geometry, placements, Reference BOM, publish, unpublish |
| `/api/project/**` | Consultant | projects, dimensions, placements, adaptations, Actual BOM lifecycle, variance, TPS |
| `/api/tps/documents/**` | Consultant | metadata, content (read-only) |
| `/api/security/me` | authenticated | current user |
| other `/api/**` | deny | — |

Verified by the 25-case role matrix in `WallcraftFlowIntegrationTest` and by probes P-3 to P-5 (Report 6).

### Observations

- `unpublish` exists (assumption A-06, REQUIRES APPROVAL; Q-16 open).
- `TpsController` serves any document id to any Consultant (N-01 / R-03).
- Unhandled exceptions return Spring's default error body (`timestamp`, `status`, `error`, `path`) instead of the
  module problem format (D-01).
