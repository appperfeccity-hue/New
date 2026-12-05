# Report 4 — Defect Register

| | |
|---|---|
| **Audit date** | 2026-12-05 |
| **Code baseline** | `ccr-37d4b53a-m4czd4` @ `20ba1b1` |
| **Rule** | Only defects with reproducible evidence are listed as defects. Plausible issues not reproduced are listed separately as **risks** (Section C). |

Severity: **Critical** (data integrity or approved-rule violation reachable in normal use, no workaround) · **High** ·
**Medium** · **Low** · **Informational**.

## A. Confirmed defects

### D-01 — Invalid classification value causes HTTP 500 (High)

| Field | Detail |
|---|---|
| Requirement | G4 §12.3 rule 6 (validate business commands inside the owning module); BR-98; problem-details error contract |
| Location | `design/internal/referencebom/ReferenceBomValidation.java:37`; `project/internal/actualbom/ActualBomValidation.java:48` |
| Actual | `BomCalculationRequest.Classification.valueOf(c)` runs on client input **before** any validation. `POST /api/design/designs/{id}/reference-bom/validate` and `PUT …/reference-bom` with `"classification":"FOO"` return **500** (`IllegalArgumentException: No enum constant …Classification.FOO`). Reproduced (Report 6, P-1). The Actual BOM preview/save path uses the same pattern. |
| Expected | 422 problem response with a `CLASSIFICATION_*` violation, as the placement path already does (`SkuAssociationValidator.parse`, line 52-57). |
| Root cause | Enum conversion placed in the DTO builders, not behind the module's validation. |
| Business impact | Designers and Consultants get an opaque server error instead of a correctable message; stack traces in logs. |
| Technical impact | Error contract broken; misleading 5xx monitoring signal. |
| Correction | Parse with a tolerant helper (as `SkuAssociationValidator.parse`) and report a violation; no business rule change. |
| Regression test | Reference and Actual BOM preview/save with an unknown classification → 422 with violation code. |

### D-02 — `null` BOM line causes HTTP 500 (Medium)

| Field | Detail |
|---|---|
| Requirement | As D-01 |
| Location | `design/internal/service/DesignService.java:392` (`toInputs`); same loop shape in `project/internal/service/ProjectService.java` `toInputs` |
| Actual | `{"lines":[null]}` → 500 `NullPointerException … "l" is null` (Report 6, P-2). |
| Expected | 422 (or 400) problem response. |
| Root cause | No null-element guard; no Bean Validation on request records. |
| Correction | Reject null elements in `ReferenceBomRequest.safeLines()` / project equivalent. |
| Regression test | Payload with a null line → 4xx problem response. |

### D-03 — F-12: anchored second panel bypasses OD-Q33 BOM cardinality (High)

| Field | Detail |
|---|---|
| Requirement | OD-Q33 (frozen), G2-R6, G2-R9 (approved) |
| Location | `bomcalculation/internal/validation/BomValidator.java:137` (owning lines = PRIMARY **and** unanchored); `:98` (anchor target must be unanchored); test `BomValidatorTest.java:130` asserts the defective behaviour |
| Actual | A second PRIMARY panel line carrying a PrimaryAnchorID is not counted; two panels can be recorded in one Zone. |
| Expected | Every PANEL-role PRIMARY line counted; anchors on PANEL lines rejected. |
| Root cause | Anchor presence used as a substitute for the Product Role (absent, see D-05). |
| Business impact | Reference and Actual BOMs can contradict the frozen one-Primary-per-Zone rule; flows into protected BOM and TPS. |
| Correction | C-12 step S-4a (assessment v1.1). Blocked on G2 reconciliation and ARCH-P2/P3 approval. |
| Regression test | BV-16 (anchor bypass), OD-C12 tests #1–#15. |

### D-04 — F-13: placement rules count every PRIMARY placement (High)

| Field | Detail |
|---|---|
| Requirement | OD-C12 decision 5, G2-R6 (approved) |
| Location | `design/internal/placement/PlacementRules.java:39`, `:65`; `project/internal/placement/ActualPlacementRules.java:33` |
| Actual | A connector/trim PRIMARY placement counts as the Zone's Primary, satisfies Zone completeness, and counts toward the three-per-Layout limit. |
| Expected | PANEL-role placements only. (Whether supporting placements are allowed at all is G2-R10, **open**, and not part of this defect.) |
| Root cause | No role reaches the placement facts. |
| Correction | S-5, S-6 (assessment v1.1). Blocked as D-03. |
| Regression test | PL-01 to PL-06. |

### D-05 — F-06: no Product Role; supporting-product anchors not enforced (High)

| Field | Detail |
|---|---|
| Requirement | OD-C12 D2, D3; G2-R1 to G2-R4, G2-R7; BR-93, BR-96a, AC-35 |
| Location | `db/migration/V2__product_schema.sql` (no role); `product/api/ProductSpecification.java` (no role); `BomValidator.java:104` (`ANCHOR_SCOPE` = same Layout), `:107` (anchor required only for OPTION) |
| Actual | Connectors and trims cannot be identified; their anchor is optional; scope is Layout, not Zone. |
| Expected | Role in Product Truth; `SUPPORTING_PRODUCT` lines anchored to a PANEL line in the same Zone. |
| Correction | S-1, S-4a. Blocked as D-03. |
| Regression test | PR-01 to PR-12; BV-04 to BV-10, BV-18. |

### D-06 — Correlation id missing from error logs (Low)

| Field | Detail |
|---|---|
| Location | `infrastructure/internal/observability/CorrelationIdFilter.java:30-35` |
| Actual | The MDC entry is removed in `finally` before the servlet container logs the unhandled exception; probe log lines show `ERROR []` (Report 6). |
| Expected | Error log lines carry the request's correlation id. |
| Correction | Log unhandled exceptions inside the filter scope (exception handler) or keep the id until container logging completes. |
| Regression test | Log-capture test on a failing request. |

### D-07 — No business or audit logging (Medium)

| Field | Detail |
|---|---|
| Requirement | L3 observability; Q-07 audit service is open (N-05) |
| Location | Whole backend: one logger (`security/internal/authentication/BootstrapUsers.java`) |
| Actual | Publication, approval, protection, TPS generation and Product Truth changes are not logged. Approver and protector identities are stored on the entity only. |
| Expected | At least operational logging of state transitions; the audit design itself is Q-07 (owner). |
| Correction | Operational INFO logs at lifecycle transitions (no business rule). Audit trail waits for Q-07. |
| Regression test | Not required (operational). |

### D-08 — No secondary indexes on foreign-key and lookup columns (Medium)

| Field | Detail |
|---|---|
| Location | `db/migration/V1`–`V6`: zero `CREATE INDEX` statements |
| Actual | Lookups such as `findByZoneIdIn…`, `findByConfigurationDesignId…` rely on table scans except where a UNIQUE constraint happens to lead with the column. |
| Expected | Indexes on FK / filter columns not already covered. |
| Business impact | None at MVP volume; degrades with data growth. |
| Correction | One additive migration with indexes. No ownership change. |
| Regression test | Migration test (Flyway on Testcontainers). |

### D-09 — Authentication not hardened for production (Medium)

| Field | Detail |
|---|---|
| Requirement | L3 TR-40 (centrally configured authentication); production readiness |
| Location | `security/internal/configuration/SecurityConfiguration.java:24-30` (HTTP Basic, stateless, CSRF disabled); `frontend/src/shared/api/client.ts:16` (Base64 credentials in `sessionStorage`); `application.yml:7` (default DB password fallback `wallcraft`) |
| Actual | Password sent on every request; no lockout or rate limit (probe P-5: 6 failures then success); users only from bootstrap configuration; no password change. |
| Expected | Production-grade authentication (decision needed: IdP / token-based). CSRF disabled is consistent with stateless Basic auth. |
| Correction | Requires an owner / architecture decision on the authentication mechanism (not specified in the supplied documents). Remove the DB password fallback for non-dev profiles. |
| Regression test | Authorization matrix tests stay; add lockout tests once a mechanism is chosen. |

### D-10 — Frontend has no automated tests and no linter (Medium)

| Field | Detail |
|---|---|
| Requirement | G4 §19.2 required testing |
| Location | `frontend/package.json` (`vitest run --passWithNoTests`); no ESLint configuration in the repository |
| Actual | Only `tsc -b` and `vite build` verify the frontend. |
| Correction | Add component tests for SKU editor, BOM editor and canvases; add a linter. |

### D-11 — F-05: CPD control parameters do not gate workflow (High, BLOCKED)

`DESIGN_PUBLISHED` / `ACTUAL_BOM_PROTECTED` are not read through the registry (CPD-06, AC-24). Blocked on G3 (C-11).

### D-12 — F-07: Babylon 3D environments not isolated; Product 3D missing (Medium, BLOCKED)

`frontend/src/shared/components/Wall3D.tsx` is shared by the Design and Project canvases; no environment owns its own
state (G4 §15.2). Product 3D (Mini PLM) is absent. Blocked on scope decision C-10.

### D-13 — Build artefact committed (Low)

`frontend/tsconfig.tsbuildinfo` is tracked by git. Remove and ignore.

### D-14 — Unused API surface and dependency (Low)

- `project/api/ProjectQueryApi` has no consumer outside `project`.
- `ProductQueryApi.listActiveProducts()` has no caller.
- `spring-boot-starter-validation` is declared (`backend/pom.xml:53`) but no Bean Validation annotation is used.

Keep only if a governing contract requires them (G2 signatures not supplied).

### D-15 — BOM violation text contradicts G2-R9 wording (Informational)

`BomValidator.java:154`: "a Zone allows exactly one PRIMARY line". Behaviour is at-most-one (correct); the message
should say "at most one".

### D-16 — Large 3D bundle chunk (Informational)

`vite build`: `Wall3D-*.js` 1.11 MB (272 kB gzip). Already lazy-loaded; acceptable for MVP.

## B. Process finding

**F-11** — development started before the L3 §16 gate (historical; cannot be undone).

## C. Risks (plausible, not reproduced)

| ID | Risk | Evidence | Severity if confirmed |
|---|---|---|---|
| R-01 | Lifecycle race: no optimistic locking (`@Version` absent everywhere). A save of Actual BOM lines that read state `PREPARED` can commit after a concurrent `validate`/`approve`; `protect` does not re-validate (`ProjectService.java:289-294`). | Code inspection only | High (protected BOM not matching what was validated) |
| R-02 | TPS PDF is written to object storage before the database commit; a rollback leaves an orphan object. | `TpsGenerationService` sequence | Low |
| R-03 | Sequential, guessable TPS and project ids combined with N-01 (no data-level permissions). | `TpsGenerationService.java:51`, `TpsController.java:25-39` | Medium (any Consultant reads any TPS) |

A concurrency test (R-01) is recommended before production.
