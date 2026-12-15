# Specification-to-Implementation Compliance Audit v1.1

**Subject:** Perfeccity WallCraft OS: implementation on branch `ccr-37d4b53a-m4czd4`, after the Group 1 corrective work (C-01 to C-08) and owner decision OD-Q33
**Audit date:** 2026-12-04
**Status:** Implementation **not declared compliant and not production-ready.** The governing inputs G1, G2 and G3 are still missing, and FAIL and NOT IMPLEMENTED items remain (Section 1.3).

**Revision history**

| Version | Change |
|---|---|
| 1.0 | Initial audit of commit `a4e5f74`. Accepted by the owner as the implementation assessment. |
| 1.1 (rev. 17) | Independent code-quality, structure and specification audit of 2026-12-05 added (`docs/audit/2026-12-05/`). New confirmed defects D-01/D-02 (HTTP 500 on malformed BOM input, reproduced), D-06 to D-10, D-13 to D-16; risks R-01 to R-03. This v1.1 matrix remains the source of Report 3. Status counts of this document unchanged. No code change. |
| 1.1 (rev. 16) | **Correction:** G2-R10 is OPEN; the rev. 14 record of it as approved is withdrawn, together with its consequences. Product Role assessment revised to v1.1 (six-category classification). AB-01 presented as a proposed ADR (`docs/decisions/adr-ab-01-product-role-lock.md`), not approved. Q-ROLE-1, Q-ROLE-2, MIG-01, MIG-02, A-11 OPEN. F-06, F-12, F-13 FAIL. Status counts unchanged. No code change. |
| 1.1 (rev. 15) | Product Role assessment and correction proposal added (`docs/compliance/product-role-assessment-v1.0.md`). Raised for the owner: G2-R10 status conflict between the owner brief (open) and the recorded approval; architecture blocker AB-01 (G2-R5 immutability needs publication state inside Product, which its dependency rules forbid); new questions Q-ROLE-1 (OPTION anchor target) and Q-ROLE-2 (role-less PRIMARY use before publication). Status counts unchanged. No code change. |
| 1.1 (rev. 14) | G2-R10 approved: supporting products are not placed geometrically (BOM lines only). F-13 now means supporting-product placements must be rejected, not only excluded from the counts. Open: MIG-01, MIG-02, REV-2, REV-5, REV-6, REV-7, the A-11 interaction. Status counts unchanged. No code change. |
| 1.1 (rev. 13) | G2-R5b interpretation corrected: creating a SKU with PRIMARY is not adding PRIMARY; the role may be assigned at creation or later but before first published-Design use (consistent with G2-R5). A-11 replacement case stays open. Status counts unchanged. No code change. |
| 1.1 (rev. 12) | G2-R5b approved: removing PRIMARY clears the role unless the role is locked by G2-R5, in which case the removal is rejected; adding PRIMARY requires a role in the same change. Observations recorded (SKU creation with PRIMARY; existing SKUs under MIG-01). G2-R10, MIG-01, MIG-02 open. Status counts unchanged. No code change. |
| 1.1 (rev. 11) | G2-R5 approved: Admin only; role assigned before first published-Design use; immutable once referenced in a published Design; no override. Observation recorded (not decided): SKUs entering a project only through Consultant replacement (A-11) are not covered by the trigger. G2-R5b, G2-R10, MIG-01, MIG-02 and REV-2 to REV-7 open. Status counts unchanged. No code change. |
| 1.1 (rev. 10) | G2-R1–R4 and G2-R6–R8 approved as proposed. G2-R5 (role assignment authority and immutability) stays OPEN, with G2-R5b, G2-R10, MIG-01, MIG-02 and REV-2 to REV-7. Status counts unchanged. No code change. |
| 1.1 (rev. 9) | G2-R9 approved: BOM validation allows **at most one** PANEL-role PRIMARY line per Zone and does not determine Zone completeness (Design/Project only). OD-Q33 preserved. G2-R5, G2-R5b, G2-R10, MIG-01, MIG-02 and REV-2 to REV-7 stay open. Status counts unchanged. No code change. |
| 1.1 (rev. 8) | G2 Product Truth role amendment drafted for approval (`docs/contracts/g2-amendment-primary-product-role-v1.0.md`). It raises open questions G2-R5b, G2-R9 (BOM "exactly one" vs. frozen OD-Q33 "at most one") and G2-R10. Status counts unchanged. No code change. |
| 1.1 (rev. 7) | OD-C12 decisions 5–7 recorded (placement counts PANEL role only; existing SKU roles by product function, owner-verified; role applies to PRIMARY-class SKUs only). G2 dependency list (G2-R1 to G2-R8) and migration requirements defined. New finding **F-13**: placement rules count every PRIMARY placement, connectors and trims included → BR-90, BR-91 and Q-33a/OD-Q33 change from PASS to FAIL. No code change. |
| 1.1 (rev. 6) | OI-C12 resolved by owner decision OD-C12; A-18 superseded; C-12 blocked on the G2 Product Truth role. F-12, BR-96a and AC-35 stay FAIL until implemented. No code change. |
| 1.1 (rev. 5) | Owner reclassification: the anchor bypass is a **validation defect (F-12)**, not an exception. OD-Q33 BOM enforcement → FAIL. OI-C12 investigation added (`docs/decisions/oi-c12-investigation.md`). No code change. |
| 1.1 (rev. 4) | OD-Q33 frozen. Connector/trim ambiguity recorded as open issue OI-C12; A-18 explicitly unresolved and shown to conflict with OD-Q33 (anchored PRIMARY lines bypass the one-per-Zone count). No code change. |
| 1.1 (rev. 3) | OD-Q33 extended to BOM validation: one PRIMARY BOM line per Zone (counted by lines, not `skuId`); quantity may exceed 1. 8 BOM regression cases plus 2 end-to-end checks. Backend suite 146 tests. |
| 1.1 (rev. 2) | OD-Q33 clarification: one Primary **placement** per Zone, even for the same `skuId`. 8 regression cases added. Backend suite 137 tests. |
| 1.1 | Re-audit after C-01 to C-08 and OD-Q33 (Q-33 closed). Rows changed by the corrections cite their regression tests. Test evidence: `test-evidence-v1.1.md`. Decision register: `docs/decisions/engineering-decisions.md`. |

---

## 0. Basis and limits of this audit

### 0.1 Documents audited against

| Ref | Document | Available to the auditor | Used as |
|---|---|---|---|
| G4 / S2 | Project Structure & Spring Modulith Architecture v1.0 (Approved) | **Yes** | Governing architecture |
| L3 | Software Architecture & Geometry Engine Technical Specification v1.4 | **Yes** | Requirement IDs (BR, DR, TR, GR, VR, CPD, AC) and the reproduced DCEL algorithm (S3 v1.1, §12) |
| G2 | **Implementation Contract Specification v1.0** | **No.** L3 §0.2 marks it "referenced; not supplied (Q-26)" | — |
| G1 | MVP Business Workflow & Developer Specification v1.0 | **No** (Q-26) | — |
| G3 | Canonical Parameter Dictionary v1.0 (frozen) | **No** (Q-26) | — |
| S3 | Corrected DCEL Construction Algorithms v1.1 (standalone) | No. Only the reproduction in L3 §12 | DCEL audit uses L3 §12 |
| OI-1.3, OD-1.4 | Owner correction instruction and decision record | Only as quoted in L3 | Approval status per L3 |

**Consequence.** The Implementation Contract Specification is named as a governing document, but it has not been supplied, so no requirement can be audited against its text. Every obligation that L3 delegates to G1, G2 or G3 is marked **NOT AUDITABLE**. These include:

- Product Truth contents (Q-13);
- consultant adaptation rules (BR-51);
- geometric validation rules (BR-37);
- CPD parameter definitions;
- publication, lifecycle and SKU-deletion contracts (Q-15, Q-16, Q-17).

Supplying G1, G2 and G3 is the first prerequisite for closing this audit.

### 0.2 Status legend

| Status | Meaning |
|---|---|
| **PASS** | The behaviour or structure required by the cited rule exists. Evidence is cited, and where noted it is covered by an automated test. |
| **FAIL** | The implementation contradicts the cited rule, or only partly satisfies it. |
| **NOT IMPLEMENTED** | The cited rule requires something that does not exist in the codebase. |
| **REQUIRES APPROVAL** | The implementation contains a behaviour the governing documents leave open (an ED or Q item, or a *Proposed* rule). The behaviour was chosen by the developer and must not be treated as approved. |
| **NOT AUDITABLE** | The rule's content lives in a document that was not supplied (G1, G2 or G3). |

"Tested" means covered by a test in `backend/src/test` or `babylon/babylon-core/test`. "Inspection" means verified by reading the code only.

### 0.3 Governance finding on process (raised first)

L3 §16 states: *"Development of an affected area MUST NOT start until its items are closed. Status: Not Yet Developer-Ready."*

Implementation went ahead while E, B, C and I items were still open. The gaps were filled with developer defaults (Section 6). This is a **FAIL against the L3 governance gate**. It is recorded here so that none of those defaults is mistaken for an approved decision. Earlier delivery notes described the implementation as "built to the two specs"; **that statement is withdrawn.**

---

## 1. Summary

### 1.1 Status of the v1.0 findings

| # | Finding (v1.0) | Rule | v1.1 status |
|---|---|---|---|
| F-01 | TPS schema duplicated the Project-to-TPS association | DR-21 | **Fixed** (C-01, V6) |
| F-02 | Consultant could move a placement outside its Zone | BR-30, BR-52 | **Fixed** (C-02) |
| F-03 | Invented proportional scaling of Zone geometry and area in TPS and 3D | BR-07, rule 11 | **Fixed** (C-03) |
| F-04 | Invented derived `PANEL_AREA_SQM` formula | G3, rule 11 | **Fixed** (C-04) |
| F-05 | CPD control parameters do not gate workflow through the registry | CPD-06, AC-24 | **Open: FAIL** (C-11, needs G3) |
| F-06 | Connector/trim lines not forced to carry a PrimaryAnchorID | BR-96a, AC-35 | **Open: FAIL** (C-12, needs Q-13/G2) |
| F-07 | Babylon environments not isolated; Product 3D missing | G4 §15.2 | **Open: FAIL** (C-10, needs scope decision) |
| F-08 | Repository layout deviations | L3 §5.3 | **Fixed** (C-07), except `internal/web` → REQUIRES APPROVAL |
| F-09 | Missing test categories | L3 §14.2, §14.4 | **Fixed** (C-06); residual gaps in §1.4 |
| F-10 | Sample data lacked the owner-named SKUs | BR-94 | **Fixed** (C-05) |
| F-11 | Development started before the L3 §16 gate | L3 §16 | **Open: FAIL** (process finding, historical) |
| F-12 | **Validation defect:** an anchored PRIMARY line is excluded from the OD-Q33 counts, so a second panel bypasses one-per-Zone | OD-Q33, BR-96 | **Open: FAIL** (new in rev. 5; fix depends on OI-C12) |
| F-13 | **Placement rules count every PRIMARY placement**, so a connector or trim counts as the Zone's Primary, can satisfy "no empty Zone" and counts towards the 3-per-Layout limit | OD-C12 decision 5, BR-90, BR-91, OD-Q33 | **Open: FAIL** (new in rev. 7; C-12, blocked on G2). (The rev. 14 note that supporting products may not be placed at all is withdrawn: G2-R10 is OPEN.) |
| N-06 | Docker not verified | — | **Verified with limits** (C-08, §4.5) |

### 1.2 Owner decision recorded

**OD-Q33 (closed 2026-12-04):**

- every Zone holds exactly one Primary **placement**; a second one is rejected even with the same `skuId` (clarification, 2026-12-04);
- every Zone has at most one PRIMARY **BOM line**, even for the same `skuId`; that line may carry any quantity (BOM extension, 2026-12-04);

**OD-Q33 is FROZEN and binding, but its BOM enforcement is not yet fully compliant because of defect F-12.** The defect must not be read as an exception to the decision.
- no empty Zone in a published design;
- at most 3 distinct Primary `skuId`s per Layout;
- reuse is permitted;
- at most 5 Zones per Layout.

It is enforced at placement (A), publication (B) and project configuration (C). BOM validation checks anchors independently but is not the authority for Zone completeness. Details are in `docs/decisions/engineering-decisions.md`.

### 1.3 Remaining FAIL and NOT IMPLEMENTED

| ID | Item | Status | Blocked by |
|---|---|---|---|
| F-05 | CPD-06 / AC-24: control parameters gate workflow | FAIL | G3 (C-11) |
| F-06 | BR-96a / AC-35: connector and trim anchors | FAIL | Decided (OD-C12); blocked on G2 Product Truth role (C-12) |
| F-12 | OD-Q33 BOM enforcement: the anchor bypass lets two Primary panels exist in one Zone (validation defect) | FAIL | Decided (OD-C12); blocked on G2 Product Truth role, then C-12 with 15 regression tests |
| F-13 | Placement validation must count PANEL-role placements only (OD-C12 decision 5) | FAIL | Decided (OD-C12); blocked on G2 Product Truth role (C-12) |
| F-07 | Project 3D and Design 3D share one component; no environment owns its own state | FAIL (2 rows) | Scope decision (C-10) |
| F-11 | L3 §16 development gate | FAIL | Historical; cannot be undone |
| N-01 | TR-30 data-level permissions | NOT IMPLEMENTED | Rule from G2 or the owner (C-09) |
| N-02 | Product 3D (Mini PLM) | NOT IMPLEMENTED | Scope decision (C-10) |
| N-03 | API contracts in `contracts/api-contracts` | NOT IMPLEMENTED | Q-26 signatures (C-15) |
| N-04 | TR-04 India-resident backups and DR | NOT IMPLEMENTED | Q-08 / Q-10 hosting decision |
| N-05 | Q-07 audit, workflow and notification services | NOT IMPLEMENTED | Owner decision Q-07 |
| BR-93 / OD-C12 | Product Truth role `PANEL` / `SUPPORTING_PRODUCT` | NOT IMPLEMENTED | G2 Product Truth contract update (C-12) |

### 1.4 Residual test gaps (not FAIL rows)

- No test injects a corrupted DCEL to exercise each T1–T12 failure path individually.
- No negative test proves that a forbidden module dependency fails the build (AC-17/18); this is inherent in `verify()`.
- The frontend has no automated tests, only a type check and a build.
- The MinIO/S3 storage path was not run in the Docker verification (§4.5).

### 1.5 Status counts (requirement rows in Sections 3–5)

| | PASS | FAIL | NOT IMPLEMENTED | REQUIRES APPROVAL | NOT AUDITABLE |
|---|---|---|---|---|---|
| v1.0 | 232 | 30 | 11 | 25 | 6 |
| v1.1 (rev. 1) | 264 | 6 | 5 | 23 | 6 |
| v1.1 (rev. 5) | 264 | 7 | 5 | 23 | 6 |
| v1.1 (rev. 6) | 264 | 7 | 6 | 22 | 6 |
| **v1.1 (rev. 7)** | **261** | **10** | **6** | **22** | **6** |

These counts come from the status column of the tables in Sections 3–5 (one count per table row; a finding may appear in several rows).

A PASS means the code satisfies the **L3/G4 wording** or an **owner decision**. Once G1 and G2 are supplied, each PASS must be re-traced to its governing clause (L3 §14.5, final paragraph).

---

## 2. Seven-module dependency matrix

### 2.1 Declared vs approved

Each declaration is copied from the corresponding `package-info.java`. Each approved value is the L3 §9.3 / G4 §11.1 table.

| Module | Declared `allowedDependencies` (evidence) | Approved (L3 §9.3) | Status |
|---|---|---|---|
| product | `{"infrastructure :: api"}` (`product/package-info.java`) | `{"infrastructure :: api"}` | **PASS** |
| design | `{"product :: api", "bomcalculation :: api", "infrastructure :: api"}` (`design/package-info.java`) | same | **PASS** |
| project | `{"product :: api", "design :: api", "bomcalculation :: api", "tps :: api", "infrastructure :: api"}` (`project/package-info.java`) | same | **PASS** |
| bomcalculation | `{"infrastructure :: api"}` (`bomcalculation/package-info.java`) | same | **PASS** |
| tps | `{"infrastructure :: api"}` (`tps/package-info.java`) | same | **PASS** |
| security | `{}` (`security/package-info.java`) | `{}`, "No permitted dependency on any module (TR-42)" | **PASS** |
| infrastructure | `{}` (`infrastructure/package-info.java`) | `{}`, same | **PASS** |

**On ED-01.** The declarations above are taken directly from the approved table in L3 §9.3. They are not derived from Spring Modulith's defaults. The empty `{}` for `security` and `infrastructure` is what §9.3 itself prescribes.

ED-01 asks one question: does an explicit `{}` really mean "nothing allowed" in the chosen Spring Modulith version? It does in 1.4.14:

- the annotation's default value is an "open" token, so an omitted attribute means *unrestricted*;
- an explicit `{}` means *none*.

This answers the verification question. The decision is still recorded as **REQUIRES APPROVAL** (D-01) until it is signed off.

### 2.2 Actual dependencies used (inspection + `ApplicationModules.verify()`)

| Consumer → Provider | Used for | Status |
|---|---|---|
| design → product::api | `ProductQueryApi` for SKU validation of placements and BOM lines | **PASS** |
| design → bomcalculation::api | `BomCalculationApi.validate/calculate` for the Reference BOM | **PASS** |
| design → infrastructure::api | `ObjectStorageApi` for DXF files | **PASS** |
| project → product::api | `ProductQueryApi` for specs, variants and classification | **PASS** |
| project → design::api | `PublishedDesignApi`, `ReferenceBomApi` (published designs only) | **PASS** |
| project → bomcalculation::api | Actual BOM validation and variance | **PASS** |
| project → tps::api | `TpsGenerationApi.generate`, called only when PROTECTED | **PASS** |
| product → infrastructure::api | `ObjectStorageApi` for SKU images | **PASS** |
| tps → infrastructure::api | `PdfRenderingApi`, `ObjectStorageApi` | **PASS** |
| bomcalculation → (none) | Pure computation; 0 repositories, entities or JDBC references | **PASS** |
| security, infrastructure → business modules | None | **PASS** |
| Any module → project | None (`ArchitectureTest.noModuleDependsOnProject`) | **PASS** |

Verification: `ArchitectureTest.verifiesModuleStructure` runs `ApplicationModules.of(WallcraftApplication.class).verify()` on every `mvn test`. It checks cycles, internal-package access and the declared dependencies.

---

## 3. Requirement-by-requirement audit

Evidence paths are relative to `backend/src/main/java/com/perfeccity/wallcraft/` unless they start with another top-level folder.

### 3.1 Governing principles and authorities (L3 §2–§4)

| ID | Requirement (abridged) | Evidence | Status |
|---|---|---|---|
| BR-01 | One fact → one authoritative owner | Schema per module (V1–V6). The duplicated TPS association was removed by C-01 (V6). Tested: `tpsSchemaHoldsNoProjectAssociation`. | **PASS** |
| BR-02 | Consuming does not confer ownership | Consumers use read-only `api` interfaces only (`ProductQueryApi`, `PublishedDesignApi`, `ReferenceBomApi`) | **PASS** |
| BR-03 | Authority ≠ module ≠ workspace ≠ capability ≠ infrastructure | 7 modules, 3 authorities; capabilities hold no authority (§2) | **PASS** |
| BR-04 | Mini PLM / CAD / Configurator are scopes, not apps | One Spring Boot app (`WallcraftApplication`); one SPA | **PASS** |
| BR-05 | One Product Truth → many designs → many projects | `design.placement.sku_id` and `project.*.sku_id` are references only | **PASS** |
| BR-06 | One authority per layer | URL matrix `security/internal/authorization/AccessRules.java` | **PASS** |
| BR-07 | Geometry = where; business = meaning; Babylon visualizes | Engine in `design/internal/geometry` with no business types (tested: `BoundaryRulesTest.geometryEngineIsIndependentOfBusinessConcepts`). The scaling in TPS and the 3D view was removed by C-03 (tested: `TpsDocumentAssemblerTest`, babylon-core `rendering.test.ts`). | **PASS** |
| BR-08 | One geometry → one topology → business association → 3D | `GeometryEngine` → `ZoneAssociation` → `Wall3D` | **PASS** |
| BR-10 | Workflow is fundamentally correct | Informational | **PASS** |
| BR-11 | Actors connect independently; three application users | `WallcraftRole {ADMIN, DESIGNER, CONSULTANT}` | **PASS** |
| BR-12 | Customers are not authenticated users | No customer role or endpoint | **PASS** |
| BR-13 | TPS shareable with recipients | PDF download only; the delivery mechanism is open (Q-18) | **REQUIRES APPROVAL** |
| DR-01 | No "every module reads/writes DB" | Schema-per-module; repositories are internal | **PASS** |
| DR-02 | Logical DB ownership per module | V1 security, V2 product, V3 design, V4 project, V5 tps; each migration touches only its own schema (checked by grep) | **PASS** |
| TR-01 | Communicate via controlled interfaces | `api` named interfaces only (verify) | **PASS** |
| DR-10 | Product owns product facts; read-only to others | `ProductQueryApi` has no mutators | **PASS** |
| DR-11 | Design owns templates, layouts, zones, placements | `design` schema | **PASS** |
| DR-12 | Reference BOM owned by Design; BOM Calculation cannot modify it | `design.reference_bom_line`. Only `DesignService.saveReferenceBom` builds lines, from Designer commands. | **PASS** |
| DR-13 | Project owns configuration and actual placement | `project` schema | **PASS** |
| DR-14 | Actual BOM owned by Project | `project.actual_bom_line`; written only by `ProjectService` | **PASS** |
| DR-15 | Calculation logic owned by BOM Calculation | `bomcalculation/internal/*` | **PASS** |
| DR-16 | Project owns protection, eligibility, request, association | `ProjectService.protect/generateTps`, `project_tps_document` | **PASS** |
| DR-17 | TPS owns assembly, PDF, artifact metadata | `tps/internal/document`, `tps_document` | **PASS** |
| DR-18 | TPS storage via Infrastructure | `TpsGenerationService` → `ObjectStorageApi` (owner `TPS`) | **PASS** |
| DR-19 | Security owns auth records | `security.app_user` | **PASS** |
| DR-20 | Infrastructure: technical config only | No infrastructure tables | **PASS** |
| DR-21 | Document identity and association not duplicated | Association and protection reference held only in `project.project_tps_document`; V6 dropped them from `tps.tps_document`; `TpsDocumentReference` carries no project id (C-01). Tested (integration). | **PASS** |
| AC-25 | Exactly two BOM records, in design and project only | `design.reference_bom_line`, `project.actual_bom_line`; no other BOM table | **PASS** |

### 3.2 Module structure and repository layout (L3 §5)

| ID / item | Requirement | Evidence | Status |
|---|---|---|---|
| TR-10 | One deployable backend | `backend/pom.xml` → `wallcraft.jar` | **PASS** |
| TR-11 | Single Maven module allowed | Root aggregator plus one module | **PASS** |
| TR-12 | Explicit `api` / `internal` boundary per module | `@NamedInterface("api")` on every `api` package | **PASS** |
| §5.3 backend packages | Canonical internal packages | All canonical packages present: `product/internal/attributes` and `infrastructure/internal/{database,events}` added (C-07). Remaining deviation: `*/internal/web` controller packages are not in the canonical tree. | **REQUIRES APPROVAL** |
| §5.3 resources | `application.yml`, `application-dev.yml`, `application-test.yml`, `db/migration` | All present; tests run with profile `test` (C-07) | **PASS** |
| §5.3 test layout | `architecture/ product/ design/ project/ bomcalculation/ tps/ integration/` | All present (C-07); also `infrastructure/` | **PASS** |
| §5.3 frontend | `src/app`, `src/modules/{product,design,project}/…`, `src/shared/…` | `src/app`; `modules/product/{sku-master,sku-editor,mini-plm}`, `modules/design/{designer-canvas,design-library,mini-cad}`, `modules/project/{consultant-canvas,project-configuration,actual-bom,tps}`; `shared/{api,components,types}` (C-07). `mini-plm` holds no implementation (N-02). | **PASS** |
| §5.3 babylon | `babylon/babylon-core/src/{engine,camera,materials,lighting,assets,geometry,rendering}` | Present | **PASS** |
| §5.3 contracts | `api-contracts/`, `parameter-dictionary/`, `architecture-contracts/` | Folders exist; `api-contracts` and `architecture-contracts` are empty (N-03); the CPD is a placeholder | **NOT IMPLEMENTED** |
| §5.3 docs | `architecture/ contracts/ decisions/ data-model/ business-workflows/ api/` | All present (C-07). `business-workflows/` states that G1 is not supplied and documents no governing workflow. | **PASS** |
| §5.3 docker | `Dockerfile`, `docker-compose.yml` | Image built and container started healthy against PostgreSQL (C-08, §4.5). MinIO/S3 path not run. | **PASS** |

### 3.3 Product module (L3 §6.1, §13.1)

| ID | Requirement | Evidence | Status |
|---|---|---|---|
| BR-20 | Permanent identity is `skuId` | `product.sku.sku_id` PK (V2) | **PASS** |
| BR-21 | One stable `skuId` per SKU | Unique identity tuple plus PK | **PASS** |
| BR-22 | `skuId` never reused | Delete = retire (`SkuService`); DB trigger blocks DELETE (V2). The mechanism itself (soft retire) is open under Q-15. | **REQUIRES APPROVAL** |
| BR-23 | Editing does not change identity | `SkuService.update`. Tested: `WallcraftFlowIntegrationTest.productTruthRules` | **PASS** |
| BR-24 | Activation does not change identity | `PUT /skus/{id}/status` changes only `status`. Tested: `activationAndRetirementKeepIdentity`. | **PASS** |
| BR-25 | No SKU version identity | No version column or table | **PASS** |
| BR-80 / 81 / 82 / 83 | Stable `skuId`, `designId`, `configurationDesignId`; source traceability | PKs; `project_configuration.source_design_id` and `source_publication_reference` | **PASS** |
| BR-84 | Publication references provide traceability | `design_template.publication_reference` = `{designId}-P{n}`. The format and content are open (Q-16). | **REQUIRES APPROVAL** |
| BR-85 | No SKU versioning | None | **PASS** |
| BR-86 / BR-44 | No design-version identity or table | No version table. **However**, `publication_count` and the `-P{n}` suffix could be read as a version counter (A-05). | **REQUIRES APPROVAL** |
| BR-87 | No BOM identity or revision history | Lines keyed by owner id + line number; no revision table | **PASS** |
| BR-87a | `skuId` never silently mutated | Service guard plus DB trigger `prevent identity change` (V2) | **PASS** |
| BR-87b | Identity-attribute edit blocked | `SkuService.update`. Tested (`productTruthRules`) | **PASS** |
| BR-88 | `skuId = FAMILY-CATEGORY-PROFILE-VARIANT` | `SkuIdentity`; DB CHECK constraint on the pattern (V2) | **PASS** |
| BR-89 | No separate SKU code | None | **PASS** |
| AC-19 | Edit / activation keeps `skuId`; no version | Edit and activation tested | **PASS** |
| AC-20 | Retired `skuId` not reissued | Tested: retire, then re-create the same identity → 409 | **PASS** |
| AC-32 | New SKU follows the pattern; no code or version stored | Integration test | **PASS** |
| AC-40 | No code path mutates `skuId` | Inspection plus trigger | **PASS** |
| AC-42 | Identity edit blocked; nothing saved | Integration test | **PASS** |
| Product Truth contents (Q-13) | Full attribute list per G2 | Attributes implemented: dims, coverage, finish, colour, material, technical specs, image. Not implemented: finish master, product geometry definition. | **NOT AUDITABLE** |
| Admin workspace capabilities (L3 §11.1) | Create, edit, activate/deactivate, delete, spec management | Screens 1–2; "delete" = retire (Q-15) | **PASS** |

### 3.4 Design module (L3 §6.2)

| ID | Requirement | Evidence | Status |
|---|---|---|---|
| BR-30 | Placement belongs to Zone, not Layout | `design.placement.zone_id` FK; position inside the Zone enforced in Design and, after C-02, in Project. Tested (unit plus integration). | **PASS** |
| BR-31 | Layout represents the design area | `design.layout` (width, height) | **PASS** |
| BR-32 | Zones are created from existing dividing geometry | Zones only from `ZoneAssociation.associate(validatedGeometry)` | **PASS** |
| BR-33 / 34 / 35 | Zone contains placements; each placement references a SKU; design references many SKUs | Schema plus `SkuAssociationValidator` | **PASS** |
| BR-36 | Published designs reusable across projects | `PublishedDesignApi`. Tested. | **PASS** |
| BR-37 | Approved geometric validation rules (G2) | — | **NOT AUDITABLE** |
| Reference BOM (S2 §5.4) | Designer-owned, manually authored | Lines only from `PUT /reference-bom` commands; no geometry-derived path | **PASS** |
| BR-40 | `designId` stable | PK; never regenerated | **PASS** |
| BR-41 | Publication reference gives traceability | See BR-84 | **REQUIRES APPROVAL** |
| BR-42 | Published designs consumable by Project | `PublishedDesignApi.getPublished`. Tested. | **PASS** |
| BR-43 | Consultant cannot modify the source design | No consultant route to `/api/design/**` except library GET. Tested (AC-03). | **PASS** |
| Save ≠ Publish (S2 §5.6) | Separate actions | `DRAFT` → `publish` endpoint; publication blockers | **PASS** |
| Published = read-only | Mandatory check #6 | `DesignService.editable` → 409. Tested. | **PASS** |
| Unpublication effect | How unpublishing affects existing projects | Projects keep their snapshot; copy and variance become unavailable (A-06) | **REQUIRES APPROVAL** |
| Draft deletion | Not mentioned in the sources | `DELETE /designs/{id}` for drafts (A-26) | **REQUIRES APPROVAL** |
| Designer workspace (L3 §11.1) | DXF import, layout, zones, placements, SKU selection, Reference BOM, publication, library | Screens 3–4 | **PASS** |

### 3.5 Project module (L3 §6.3)

| ID | Requirement | Evidence | Status |
|---|---|---|---|
| Identity (S2 §6.3) | `configurationDesignId`; retains source design and publication reference | `project_configuration`. Tested (AC-27). | **PASS** |
| BR-50 | Project owns dims, finishes, variants, adaptations, placements, states, Actual BOM | `project` schema | **PASS** |
| BR-51 | Adapt only within approved rules (G2) | Rules not supplied. Implemented by assumption: A-11 to A-15. | **NOT AUDITABLE** |
| BR-52 | Consultant cannot create or modify layout/zone topology | No zone, layout or placement create/delete endpoint under `/api/project`; zones are snapshots; placement position confined to its source Zone (C-02); every Zone keeps one Primary (OD-Q33 level C). Tested. | **PASS** |
| Actual BOM (S2 §6.5) | Consultant-owned, manually prepared | Save, preview and copy endpoints; quantities are explicit | **PASS** |
| Reference → Actual copy | Not specified | `copy-reference` pre-fills explicit quantities on Consultant request (A-15) | **REQUIRES APPROVAL** |
| Lifecycle (S2 §6.6) | PREPARE → VALIDATE → APPROVE → PROTECT | `ActualBomState`; `ProjectService.validate/approve/protect`. Tested. | **PASS** |
| BR-55 | Only PROTECTED is eligible for TPS | `ProjectService.generateTps` → 409. Tested for PREPARED. | **PASS** |
| BR-56 | Protection decision belongs to Project | `ProjectService.protect` | **PASS** |
| Post-PROTECT (Q-17) | Not defined | Reopen refused (409); TPS can be regenerated repeatedly (A-08) | **REQUIRES APPROVAL** |
| Approver (Q-27e) | Separate approver open | The same Consultant prepares and approves (A-09) | **REQUIRES APPROVAL** |
| Actual BOM screen (Q-27f) | Canvas vs separate interface open | Editor embedded in the Consultant Canvas (A-10) | **REQUIRES APPROVAL** |
| AC-03 | Source design unchanged; source refs retained | Integration test | **PASS** |
| AC-27 | Project holds source refs | Integration test | **PASS** |
| Consultant workspace (L3 §11.1) | Selection, instantiation, dims, finish/variant, adaptations, placement, Actual BOM, validate/approve/protect, TPS | Screens 5–7 | **PASS** |

### 3.6 Placement and BOM classification (L3 §6.4)

| ID | Requirement | Evidence | Status |
|---|---|---|---|
| BR-90 | One Primary per Zone | Maximum one Primary **placement** per Zone, same `skuId` included (OD-Q33 clarification). Enforced at placement, publication and project. Tested: `PlacementRulesTest.OdQ33PlacementCardinality` cases 1–7, `ActualPlacementRulesTest` case 8, integration. **F-13:** every PRIMARY placement is counted, connectors and trims included; OD-C12 decision 5 requires PANEL-role placements only. | **FAIL** |
| BR-91 | Max 3 Primary SKUs per Layout | At most 3 **distinct** Primary `skuId`s per Layout (OD-Q33), enforced at placement, publication, project configuration and BOM validation. Tested. **F-13 / F-12:** connector and trim SKUs are counted; OD-C12 decisions 4–5 require PANEL-role SKUs only. | **FAIL** |
| BR-92 | Primary reuse across Zones | Permitted (OD-Q33, closed). Tested: `levelA_reuseOfAPrimarySkuAcrossZonesIsPermitted`, integration (Z2 reuses Z1's Primary). | **PASS** |
| Q-33a / OD-Q33 | Every Zone holds exactly one Primary; no empty Zone in a published design | `PlacementRules.completeness` at publication (level B); `ActualPlacementRules` (level C). Tested: integration test blocks publication with an OPTION-only Zone and an empty Zone. **F-13:** a Zone holding only a connector or trim placement passes; OD-C12 decision 5 requires a PANEL-role placement. | **FAIL** |
| BR-93 | PRIMARY; connectors and trims are child BOM items | Decided by OD-C12: PRIMARY with Product Truth role `SUPPORTING_PRODUCT`. Not implemented: no role attribute yet (blocked on G2). | **NOT IMPLEMENTED** |
| BR-94 | OPTION includes lighting and the ST-PVC-BASE-10 / ST-PVC-BACK-05 sheets | Dev sample data uses `ST-PVC-BASE-10` and `ST-PVC-BACK-05` as OPTION (C-05). Tested. | **PASS** |
| BR-95 | ADD-ON requires PRIMARY; independent of OPTION | `BomValidator.checkCombination` | **PASS** |
| BR-96 | PrimaryAnchorID = line → owning Primary | `primary_anchor_line_no`; `BomValidator` anchor checks | **PASS** |
| BR-96a | Connectors, trims and OPTION carry the anchor | OPTION enforced (`ANCHOR_REQUIRED`). Connectors and trims cannot be identified, so their anchor is not enforced (F-06). Anchor alone is used as proof of child status (F-12). See OI-C12. | **FAIL** |
| BR-96b | Independent ADD-ON not forced to anchor | No anchor required for ADD_ON. Unit test. | **PASS** |
| BR-96c | Anchor is not a SKU, BOM or geometric identity | Line number within the same BOM | **PASS** |
| BR-97 | Installation Products are not a 4th class | `installation_product` flag; classification null. Unit test. | **PASS** |
| BR-98 | Line class must be permitted by Product Truth | `CLASSIFICATION_NOT_PERMITTED`. Unit test. | **PASS** |
| BR-99 | Design and Project record usage only; BOM Calculation persists none | No classification mutators outside `product` | **PASS** |
| BR-100 | P, P+O, P+A, P+O+A valid; others invalid | Unit tests (`BomValidatorTest`) | **PASS** |
| BR-101 | Checked at Zone, Layout and BOM level | `checkCombination` at three levels; zone scope = layout + zone. Unit test. | **PASS** |
| OD-Q33 BOM | One PRIMARY **panel** BOM line per Zone, any quantity; not the authority for Zone completeness | The line count is implemented and tested (`BomValidatorTest.OdQ33BomLineCardinality`). **Defect F-12:** a second panel line carrying a PrimaryAnchorID is treated as a child and escapes the count, so two different Primary panels can exist in one Zone. Enforcement is therefore **not fully compliant**. The owner decision is unaffected. | **FAIL** |
| BR-102 | Enforced by design on save and by project on prepare and approve | `DesignService.saveReferenceBom`, `ProjectService.saveActualBom/validate/approve`. Integration test. | **PASS** |
| BR-103 | BOM Calculation validates and reports only | Returns `BomCalculationResult`; immutable records; no persistence | **PASS** |
| BR-104 | TPS consumes only protected, approved Actual BOM | See BR-55 | **PASS** |
| AC-33 | Second Primary in a Zone rejected | Integration test (422) | **PASS** |
| AC-34 | ≤ 3 Primary per Layout | Unit test | **PASS** |
| AC-35 | Anchors per BR-96 | See BR-96a | **FAIL** |
| AC-36 | Combination validity at 3 levels | Unit tests | **PASS** |
| AC-37 | Non-permitted class refused | Unit test | **PASS** |
| AC-38 | No public API changes permitted class outside product | Inspection of all `api` packages | **PASS** |
| AC-39 | Installation Product not a 4th class | Unit test | **PASS** |
| AC-43 | Invalid Reference BOM rejected on save | Integration test (422) | **PASS** |
| AC-44 | Invalid Actual BOM rejected on prepare and approve | Save path tested; approve re-validates by inspection | **PASS** |
| AC-45 | Violations reported; no mutation | Inspection | **PASS** |

### 3.7 BOM Calculation module (L3 §7.1)

| ID / item | Requirement | Evidence | Status |
|---|---|---|---|
| Packages | `calculation`, `comparison`, `validation`, `variance` | Present | **PASS** |
| Interaction (S2 §7.4) | Immutable request DTO in; results to caller | `BomCalculationRequest` record with `List.copyOf` | **PASS** |
| §7.5 a–d | No dependency on product, design or project persistence; no repository access | 0 repository, entity or JDBC references in `bomcalculation` | **PASS** |
| §7.5 e–f | Owns no BOM persistence | No schema (L3 §10.1) | **PASS** |
| §7.5 g | Does not change quantities | No mutators; results are new objects | **PASS** |
| §7.5 h–i | Does not approve or protect | Lifecycle only in `project` | **PASS** |
| §7.5 j | No quantities from geometry | No geometry input in the request DTO | **PASS** |
| §7.5 k | No unapproved quantity formulas | Totals are sums of explicit inputs only (`BomTotals`). See F-04 for the CPD derived parameter (product side). | **PASS** |
| DR-15 | Owns calculation logic | — | **PASS** |
| AC-07 | Quantities unchanged after a call | Structural (immutable DTOs); no dedicated test | **PASS** |

### 3.8 TPS module (L3 §7.2)

| ID / item | Requirement | Evidence | Status |
|---|---|---|---|
| Packages | `generation`, `document`, `validation`, `storage` | Present | **PASS** |
| Request (S2 §8.3) | Project identity, source design, publication ref, approved config, actual placement, protected BOM snapshot, protection ref | `TpsGenerationRequest` fields | **PASS** |
| Sequence (S2 §8.4) | 9 steps | `ProjectService.generateTps` → `TpsGenerationService` (validate, render, store, return reference) | **PASS** |
| TR-20 / TR-21 | Project → TPS only | `tps` imports nothing from `project` (grep: 0) | **PASS** |
| TR-22 | No access to project tables | No FK or query into `project`; verify | **PASS** |
| TR-23 | Data via request contract | — | **PASS** |
| BR-60 | Project verifies protection first | `generateTps` state check | **PASS** |
| BR-61 | TPS validates technically only | `TpsRequestValidator` | **PASS** |
| Title (S2 §8.7) | Exact official title | `TpsGenerationApi.OFFICIAL_TITLE`; printed as the PDF title. Integration test. | **PASS** |
| BR-62 | Technical production and installation info | Sections: identification, layouts and zones, placements, protected BOM, products, adaptations, installation notes | **PASS** |
| BR-63 | No prices, labour, freight, discounts, margins, GST, payment | No such field in any contract or schema. Tested: `TpsDocumentAssemblerTest.containsNoCommercialContentOutsideTheExclusionStatement`, `.requestContractHasNoCommercialField`. | **PASS** |
| TPS content scope | Exact required sections (G2) | The section set was chosen by the developer (A-25) | **REQUIRES APPROVAL** |
| Actual Zone area / scaled drawing | No derived geometry in TPS | Removed (C-03): published geometry drawn unscaled, actual dimensions stated only. Tested (unit plus PDF text). | **PASS** |
| AC-04 | TPS refused before PROTECTED | Tested in PREPARED, VALIDATED and APPROVED | **PASS** |
| AC-05 | TPS gets only an immutable DTO | Structural plus verify | **PASS** |
| AC-06 | Title and no commercial content | Exact title and content tested | **PASS** |

### 3.9 Security and Infrastructure (L3 §8)

| ID | Requirement | Evidence | Status |
|---|---|---|---|
| Actor permissions (S2 §9.3) | Admin: product. Designer: design plus product reads. Consultant: project plus product and design reads. | `AccessRules` matrix. Integration test `accessMatrixIsEnforced` (subset). | **PASS** |
| AC-08 | No customer or manufacturing login | Roles enum has three values | **PASS** |
| TR-30 | Distinguish authentication, role, ownership, module access and **data-level** permissions | Authentication, role and module access are present; no data-level (per-record) permission (N-01) | **NOT IMPLEMENTED** |
| BR-70 / AC-09 | Read permission ≠ modify | `GET /api/product/**` for all roles, writes ADMIN only. Tested for one write path. | **PASS** |
| TR-31 | Business modules validate their own commands | Validation in `*Service` | **PASS** |
| TR-32 / TR-40 / TR-41 | Central enforcement; no dependency on security internals | `SecurityConfiguration`; modules use only Spring's `SecurityContextHolder`; verify passes | **PASS** |
| TR-42 | Infrastructure and Security do not depend on business modules | `{}` declarations; verify | **PASS** |
| Infrastructure packages | `database`, `storage`, `pdf`, `events`, `configuration`, `observability` | All present (C-07). `database` and `events` document that Spring Boot auto-configuration and synchronous APIs are used; neither holds business logic. | **PASS** |
| Infrastructure boundaries (S2 §10.3) | Owns no business data, no decisions, no calculations | Storage, PDF, SPA forwarding and correlation IDs only | **PASS** |
| Authentication mechanism | Not specified | HTTP Basic plus bootstrap users (A-22) | **REQUIRES APPROVAL** |
| Shared services (Q-07) | Audit, workflow, notification | Not present (N-05) | **NOT IMPLEMENTED** |

### 3.10 Dependency, API and persistence rules (L3 §9–§10)

| ID | Requirement | Evidence | Status |
|---|---|---|---|
| §9.2 #1–#11 | Prohibited dependencies | Verify passes; declarations in §2 | **PASS** |
| Circular / cross-repository / cross-entity / cross-mutation | Prohibited | Verify; no foreign keys across schemas | **PASS** |
| §9.3 | Declaration for every module; `@NamedInterface("api")` on every `api` package | §2.1 | **PASS** |
| TR-43 | BOM Calculation and TPS do not depend on input providers | §2.2 | **PASS** |
| TR-50 | Only necessary public interfaces | `api` packages contain the §9.5 types; `security.api` is empty | **PASS** |
| TR-51 | Immutable DTOs | Java records throughout `api` | **PASS** |
| TR-52 | No JPA entities across modules | No `@Entity` in any `api` package | **PASS** |
| TR-53 | No exposed repositories | Repositories in `internal/persistence` | **PASS** |
| TR-54 | No direct modification by another module | No mutating `api` methods except `TpsGenerationApi.generate` (the approved Project → TPS call) and `ObjectStorageApi` (owner-guarded) | **PASS** |
| TR-55 | Business commands validated by the owning module | — | **PASS** |
| TR-56 | Explicit request and response contracts | Records; REST DTOs | **PASS** |
| TR-57 / TR-58 | Events only where appropriate; no bypass | No application events used | **PASS** |
| §9.5 | Published API types | All listed types present with the exact names | **PASS** |
| API signatures beyond §7.2 | Not supplied (Q-26) | Method signatures chosen by the developer | **NOT AUDITABLE** |
| DR-30 – DR-34 | Entities and repositories owned per module; no shared entities; no cross writes | Verify; schema per module | **PASS** |
| DR-35 | Ownership documented | `docs/architecture/README.md`; no `docs/data-model/` | **PASS** |
| DR-36 | Flyway central | `spring.flyway`; `db/migration` V1–V5 | **PASS** |
| DR-37 | Migrations respect ownership | Each file touches one schema (grep evidence in §3.1) | **PASS** |
| §10.1 | Five schemas; BOM Calculation has none | V1–V5 | **PASS** |
| DR-40 – DR-45 | Storage ownership per module | `ObjectStorageApi.StorageOwner` prefixes plus `OwnershipGuard` (caller-package check) | **PASS** |
| DR-46 | No modification of another module's objects | `OwnershipGuard`. Tested: `OwnershipGuardTest`. | **PASS** |
| DR-47 | Storage is not a business database | Files only; metadata in owner schemas | **PASS** |
| TR-02 | Storage separation | Separate prefixes per owner | **PASS** |
| TR-03 | Processing is not a module | Geometry in `design/internal/geometry`; PDF in infrastructure | **PASS** |
| TR-04 | India-resident backups and DR | Deployment concern (N-04, Q-10) | **NOT IMPLEMENTED** |

### 3.11 Frontend and Babylon.js (L3 §11)

| ID / item | Requirement | Evidence | Status |
|---|---|---|---|
| Seven screens (S2 §16.5) | Screens 1–7 | `frontend/src/pages/**`; Playwright walk-through (manual) | **PASS** |
| No customer login | — | Login only for three roles | **PASS** |
| Frontend mirrors authorities | Route guard per role | `App.tsx` `RequireRole` | **PASS** |
| Shared stateless library | `@wallcraft/babylon-core` | `babylon/babylon-core` | **PASS** |
| Babylon Core MUST NOT own business items | SKU, Product, Design, Project, BOM, pricing, persistence, APIs, lifecycle | grep: no `fetch`, `/api/`, BOM or price references in `babylon-core/src` | **PASS** |
| Babylon Core provides only rendering utilities | Engine, camera, lighting, materials, assets, mesh, geometry visualization | Present. `geometry/polygon.ts` also exports `contains()`, which is unused but could be misused for validation. | **PASS** |
| Product 3D (Mini PLM) | Isolated environment | Missing (N-02) | **NOT IMPLEMENTED** |
| Design 3D (Mini CAD) | Isolated environment | `components/Wall3D` used by the Designer Canvas | **PASS** |
| Project 3D (Mini Configurator) | Isolated environment | Same shared component as Design 3D (F-07) | **FAIL** |
| Each environment owns its own state | — | Not isolated (F-07) | **FAIL** |
| AC-15 | Babylon consumes only validated geometry | `renderWall` takes backend zone polygons and renders them unscaled. Tested: babylon-core `rendering.test.ts`. | **PASS** |
| L3 §11.3 / S3 §14.2 | Engine independent of rendering | `design/internal/geometry` has no frontend coupling | **PASS** |

### 3.12 Geometry Processing Engine / DCEL (L3 §12, reproducing S3 v1.1)

| ID | Requirement | Evidence (`design/internal/geometry/…`) | Status |
|---|---|---|---|
| GR-01 | Face ≠ Zone ≠ Placement ≠ SKU | `ValidatedGeometry.FaceResult` (geometry) vs `zone/Zone` (business) | **PASS** |
| GR-02 | Rectangular layouts | `GeometryEngine` stage 1 builds four boundary segments | **PASS** |
| GR-03 / GR-04 | Origin bottom-left; mm; X width, Y height | `GeometryInput`; `PrecisionModel` | **PASS** |
| GR-05 | Straight wall = one layout | `WallType.STRAIGHT(1)` | **PASS** |
| GR-06 | L-corner = separate rectangular layouts | `WallType.L_CORNER(2)`; the model is open under Q-27h (A-04) | **REQUIRES APPROVAL** |
| GR-07 / GR-08 | 1–5 zones | `ZoneAssociation.MAX_ZONES`; ≥ 1 by construction | **PASS** |
| GR-09 / GR-10 | Zone ↔ one bounded face; infinite face never a zone | `ZoneAssociation.associate` uses bounded faces only | **PASS** |
| GR-11 | Designer selects existing DXF geometry | Geometry API accepts `entityIds` of the uploaded DXF only | **PASS** |
| GR-12 | No manual dividing lines | No coordinate-input endpoint | **PASS** |
| GR-13 – GR-16 | Strict one-to-one; none unassigned; no infinite zone | `ZoneAssociation.check/associate` | **PASS** |
| GR-17 | More than 5 faces rejected | `ZoneAssociation.check`. Tested: `ZoneAssociationTest.sixFacesAreRejected`; re-checked at publication. | **PASS** |
| GR-18 | Σ zone area = layout area within tolerance | `ZoneAssociation` Stage B; tolerance = 1 mm² (ED-04, A-01) | **REQUIRES APPROVAL** |
| GR-20 / GR-65 | `h.next = predecessor_CCW(h.twin)`; reciprocal prev | `GeometryEngine` stage 11; validator T4–T6 | **PASS** |
| GR-30 – GR-33 | Boundary always included plus selected DXF; integrated before DCEL | Stages 1–2 | **PASS** |
| GR-31 | LINE, LWPOLYLINE, POLYLINE, ARC | `dxf/DxfParser`. Tested: `DxfParserTest` (including POLYLINE). | **PASS** |
| GR-35 | Normalization to mm; transformation; reject invalid coordinates; deterministic | Stage 3: unit factor, origin offset, non-finite and range rejection. Tested. | **PASS** |
| GR-36 | Precision model explicitly defined | `PrecisionModel` defines representation, quantization, tolerances and predicates; **values are developer defaults** (ED-02 to ED-04) | **REQUIRES APPROVAL** |
| GR-37 | No independent snapping across stages | Single quantization at stage 3; exact integer predicates afterwards | **PASS** |
| GR-40 – GR-42 | Arcs linearized under defined limits; same pipeline | `ArcApproximation` (0.5 mm chord, 10° step, endpoints preserved). Limits are ED-05/06 (A-01). Tested. | **REQUIRES APPROVAL** |
| GR-45 / VR-01 | No half-edges before planarization; planarization output conditions | `Noder` runs before DCEL construction; zero-length, duplicate and overlap handling. Tested. | **PASS** |
| Intersection table (8 cases) | Proper crossing, endpoint touch, endpoint merge, T-junction, collinear overlap, duplicates, near-coincident, multi-meet | `Noder`. Tests: `properCrossing…`, `endpointTouching…`, `tJunction…`, `collinearOverlap…`, `duplicateSegments…`, `nearlyCoincident…`, `multipleSegmentsMeeting…` | **PASS** |
| Containment policy / GR-48 | Outside rejected; no silent clipping | Stage 3 containment check. Tested. Crossing-boundary handling is ED-08 (A-02). | **REQUIRES APPROVAL** |
| GR-50 / GR-51 | One vertex per distinct point; equivalent endpoints share a vertex | Stage 7 registry keyed by quantized point | **PASS** |
| GR-55 / GR-56 | Two half-edges per edge; reciprocal twins | Stages 8–9; validator T1–T3; H = 2E asserted in tests | **PASS** |
| GR-60 / GR-61 | Deterministic CCW sort with robust predicates; ambiguous collinear configurations rejected | `compareCcw` uses an exact cross product; `AMBIGUOUS_ROTATION` | **PASS** |
| Stage 12 | Face extraction with reassignment rejection | `GeometryEngine` stage 12 | **PASS** |
| GR-70 | One simple cycle per bounded face; holes, dangling edges and disconnected parts rejected | Validator T12; connectivity check. Tests: `danglingEdge…`, `floatingClosedShape…` | **PASS** |
| GR-75 – GR-77 | Infinite face = exterior, CW; identified by orientation, boundary and incidence, not area alone | Stage 13 (half-edge leaving (0,0) along +y); stage 14 checks CW orientation and that the infinite face follows the boundary | **PASS** |
| T1 – T12 | Structural validation | `DcelValidator` codes T1–T12. Exercised on every valid run; **no test injects a corrupted DCEL**. | **PASS** |
| VR-10 | Geometric validation | `DcelValidator` stage 16 | **PASS** |
| VR-11 | Edge incidence (internal and boundary) | T10, T11 | **PASS** |
| VR-20 / VR-21 | Euler with undirected E; combined with other checks | Validator; tests assert V − E + F = 2 and H = 2E | **PASS** |
| Stage A / VR-30 | Σ bounded area = layout area; no gaps, overlaps or out-of-layout faces; coverage; adjacency | `validateAreaAndPartition` | **PASS** |
| §12.11 | Opposite-face O(1); adjacency enumeration O(k); infinite face excluded | `FaceResult.adjacentFaces` excludes infinite | **PASS** |
| §12.12 | Single-process, deterministic | Synchronous in-process; SHA-256 fingerprint. Tested (`deterministic`). | **PASS** |
| GR-80 / AC-11 | Atomic; nothing released on failure | `GeometryRejectedException` thrown before `ZoneAssociation` and before any write | **PASS** |
| GR-81 / GR-82 | Engine builds candidates only; persists no zones, placements, SKUs or BOM | The engine has no repositories; `DesignService` persists zones (ED-10, A-01) | **PASS** |
| ED-10 | Where the engine runs and what "commit" writes | Backend, in-process; zones plus fingerprint persisted in `design` (A-01) | **REQUIRES APPROVAL** |
| AC-10, AC-12, AC-13, AC-14, AC-16 | Engine acceptance | `GeometryEngineTest` (Normal, Degenerate, Invalid, deterministic) | **PASS** |
| AC-26 | No BOM quantity from geometry | No code path from geometry to any BOM line | **PASS** |
| AC-28 | Golden datasets (ED-11) | The developer's datasets pass; ED-11 datasets are not approved | **REQUIRES APPROVAL** |
| AC-29 | N faces → N zones, one-to-one | Integration test (3 zones) | **PASS** |
| AC-30 | More than 5 faces rejected | Tested (`ZoneAssociationTest`) | **PASS** |
| AC-31 | Zone area sum within tolerance | Implemented; tolerance pending ED-04 | **REQUIRES APPROVAL** |

### 3.13 Canonical Parameter Dictionary (L3 §13.2)

| ID | Requirement | Evidence | Status |
|---|---|---|---|
| G3 content | Frozen CPD v1.0 definitions | `contracts/parameter-dictionary/cpd-v1.0.json` is a **placeholder written by the developer** | **NOT AUDITABLE** |
| CPD-01 – CPD-04 | Type, required, nullable, persistenceOwner per parameter | `ParameterRegistry.load` validates all four | **PASS** |
| CPD-05 / AC-21 | Derived parameters protected | `TechnicalSpecificationPolicy` rejects derived input. Tested: `ParameterRegistryTest.derivedParameterCannotBeInput`. | **PASS** |
| CPD-06 / AC-24 | Control parameters gate workflow | Not wired to the registry (F-05) | **FAIL** |
| CPD-07 / CPD-08 / AC-22 | One registry; invalid definition rejected at load | Tested: `ParameterRegistryTest` (3 cases) | **PASS** |
| CPD-09 | No geometry-to-BOM calculation | None | **PASS** |
| Invented derived parameter | No unapproved formula | `PANEL_AREA_SQM` and its formula removed (C-04). Tested. | **PASS** |
| AC-23 / AC-41 | Values persisted only by `persistenceOwner` | Design and project values are stored in their own schemas but are not bound to CPD codes; cannot be verified until G3 arrives | **NOT AUDITABLE** |

---

## 4. Verification requirements (L3 §14)

### 4.1 Mandatory architecture checks (S2 §19.3)

| # | Check | Evidence | Status |
|---|---|---|---|
| 1 | No circular dependencies | `modules.verify()` | **PASS** |
| 2 | No unauthorized internal access | `modules.verify()` | **PASS** |
| 3 | No cross-module repository access | `modules.verify()` (repositories are internal) | **PASS** |
| 4 | No duplicate ownership | C-01; tested | **PASS** |
| 5 | No unauthorized Product Truth mutation | No write API outside product; ADMIN-only writes; trigger | **PASS** |
| 6 | No modification of published Design Truth | Integration test (409) | **PASS** |
| 7 | No unauthorized Actual BOM mutation | Writes only in `ProjectService` when PREPARED. Integration test (409 when locked). | **PASS** |
| 8 | No TPS before protection | Integration test | **PASS** |
| 9 | TPS has no project repository access | Verify plus grep | **PASS** |
| 10 | BOM Calculation does not mutate BOMs | Structural (immutable DTOs, no persistence: `BoundaryRulesTest.bomCalculationHasNoPersistence`); `VarianceCalculatorTest` asserts inputs unchanged | **PASS** |
| 11 | Babylon Core has no business persistence | Automated: babylon-core `rendering.test.ts` boundary checks | **PASS** |
| 12 | Dependencies declared and verified | §2 | **PASS** |
| 14.1 | `ArchitectureTest` with `modules.verify()` in the build | `ArchitectureTest.verifiesModuleStructure` runs in `mvn test` | **PASS** |
| AC-01 | Verify passes | — | **PASS** |
| AC-17 / AC-18 | Violations fail the build | Inherent to verify; **no negative test** | **PASS** |

### 4.2 AC-02 and others not listed above

| ID | Evidence | Status |
|---|---|---|
| AC-02 | `ProductQueryApi` is read-only; no other module holds product repositories | **PASS** |

### 4.3 Required test categories (S2 §19.2)

| Category | Present | Status |
|---|---|---|
| Architecture | `ArchitectureTest` (4 tests) | **PASS** |
| API boundary | `BoundaryRulesTest` (3 API rules) | **PASS** |
| Product (SKU ownership, lifecycle) | `product/…/ParameterRegistryTest`; integration tests for identity, activation, retirement and DB triggers | **PASS** |
| Design (geometry, publication) | Geometry unit tests; publication only in integration | **PASS** |
| Project (configuration, adaptations) | `project/…/ActualPlacementRulesTest`; integration flow | **PASS** |
| BOM (calculation, comparison) | `BomValidatorTest`, `VarianceCalculatorTest` | **PASS** |
| TPS (protected input, generation) | `tps/…/TpsDocumentAssemblerTest`; integration (AC-04 in three states, PDF text) | **PASS** |
| Authorization | 25-case role matrix (`roleMatrix`) | **PASS** |
| Persistence (ownership) | `PersistenceOwnershipTest`, `BoundaryRulesTest.entitiesAndRepositoriesAreModuleInternal`, C-01 schema check | **PASS** |
| Integration | `WallcraftFlowIntegrationTest` | **PASS** |
| Migration | `PersistenceOwnershipTest`; `databaseEnforcesIdentityAndRetirement` (V2 triggers); V6 column check | **PASS** |
| Storage (module-level access) | `OwnershipGuardTest` | **PASS** |

### 4.4 Geometry engine test categories (S3 §17)

| Category | Evidence | Status |
|---|---|---|
| Layout | `rectangularLayoutWithoutDividersIsOneFace`, `invalidLayoutIsRejected` | **PASS** |
| DXF LINE, LWPOLYLINE, POLYLINE, ARC | `DxfParserTest` (7 cases) | **PASS** |
| Normalization | `unitConversionAndOriginTranslation`, `nonFiniteCoordinateIsRejected` | **PASS** |
| Intersections | `properCrossing…`, `NoderTest` | **PASS** |
| T-junctions | `tJunctionCreatesSharedDegreeThreeVertex` | **PASS** |
| Collinear | `collinearOverlapIsResolved`, `duplicateSegmentsAreRemoved` | **PASS** |
| Vertices | `nearlyCoincidentEndpoints…` | **PASS** |
| Half-edges, twins, angular sort, next/prev | Asserted indirectly (H = 2E; validator T1–T6 on every run); no direct structural tests | **PASS** |
| Faces, infinite face, orientation | `assertValidSubdivision` (CCW, face count = bounded + 1) | **PASS** |
| Euler | Asserted in every valid case | **PASS** |
| Area (Shoelace) | Independent shoelace recomputation in the test | **PASS** |
| Partition | Area-sum assertion; out-of-bounds assertion | **PASS** |
| Containment | `geometryOutsideTheLayoutIsRejectedNotClipped` | **PASS** |
| Invalid input | `Invalid` nested class (7 tests) | **PASS** |
| Business separation | `BoundaryRulesTest.geometryEngineIsIndependentOfBusinessConcepts`, `.noBomIsDerivedFromGeometry` | **PASS** |
| Rendering (only validated geometry reaches Babylon) | babylon-core `rendering.test.ts` | **PASS** |

---

### 4.5 Docker verification (C-08)

| Step | Result |
|---|---|
| `docker/Dockerfile` (unchanged) built through all three stages: npm ci + Vite build, Maven package, JRE runtime | **Built** in 1 min 16 s |
| Container started with `docker/docker-compose.yml` (PostgreSQL 16, profile `dev`) | **Healthy** (Dockerfile `HEALTHCHECK`, `/actuator/health` = 200) |
| Flyway in the container | V1–V6 and V100 applied |
| Smoke requests | SPA served at `/`; `GET /api/security/me` as designer → DESIGNER; `GET /api/product/skus/ST-PVC-BASE-10` → OK; designer on `/api/project/projects` → 403 |

**Limits of this verification:**

1. **TLS interception.** This sandbox intercepts TLS. The build therefore ran from a sandbox-only copy of the Dockerfile that adds two lines to import the proxy CA (npm and Maven stages) and runs with `--network host`. The image build steps are otherwise identical. The unmodified Dockerfile has not been run on a network without TLS interception.
2. **Base image source.** Docker Hub refused anonymous pulls (HTTP 429). The official base images were pulled from Docker Hub's mirror `mirror.gcr.io/library/*` and tagged with the names the Dockerfile uses.
3. **MinIO not run.** `minio/minio` could not be pulled: Docker Hub refused it and `quay.io` is not allowed by this environment's network policy. The compose stack therefore ran with `WALLCRAFT_STORAGE_TYPE=filesystem`. **The S3/MinIO storage path in docker-compose is not verified.**

---

## 5. Architectural governance rules (L3 §15)

| Rule | Status | Note |
|---|---|---|
| 1 Independent authority | **PASS** | |
| 2 Single ownership | **PASS** | C-01 |
| 3 Controlled consumption | **PASS** | |
| 4 No unauthorized mutation | **PASS** | |
| 5 Capability separation | **PASS** | |
| 6 Persistence ownership | **PASS** | |
| 7 Explicit dependencies | **PASS** | |
| 8 No circular dependencies | **PASS** | |
| 9 No direct cross-module persistence | **PASS** | |
| 10 Stable identity | **PASS** | |
| 11 No unapproved calculation | **PASS** | C-03 and C-04 removed both unapproved calculations |
| 12 No unapproved architecture expansion | **PASS** | No extra modules, services or schemas |
| L3 §16 development gate | **FAIL** | F-11 |

---

## 6. Developer assumptions (all **REQUIRES APPROVAL** until decided)

| ID | Assumption implemented | Open item | Where |
|---|---|---|---|
| A-01 | Precision: integer micrometres; quantize with `floor(mm×1000+0.5)`; ±100 m limit; exact predicates; 1 mm² area tolerance; arcs at ≤ 0.5 mm chord deviation and ≤ 10° per segment; engine runs in the backend and persists zones plus a fingerprint | ED-02–ED-06, ED-10 | `PrecisionModel`, `ArcApproximation`, `DesignService.processGeometry` |
| A-02 | Any geometry beyond the layout boundary is rejected, never split or clipped | ED-08, Q-22 | `GeometryEngine` |
| A-03 | Unitless DXF read as millimetres; Designer may override the unit and set an origin offset | ED-13, Q-25 | `DxfParser`, Designer Canvas |
| A-04 | L-corner = two independent layouts A and B | Q-27h | `WallType` |
| A-05 | Publication reference `{designId}-P{n}`; `publication_count` column | Q-16, BR-44 | `PublicationPolicy` |
| A-06 | Unpublish keeps project snapshots; Reference BOM copy and variance then unavailable | Q-16 | `SourceDesignResolver` |
| A-07 | SKU deletion = retire; physical delete blocked by trigger | Q-15 | `SkuService`, V2 |
| A-08 | Protected = immutable (reopen refused); TPS may be regenerated any number of times | Q-17 | `ProjectService` |
| A-09 | The preparing Consultant also approves | Q-27e | `ProjectService.approve` |
| A-10 | Actual BOM edited inside the Consultant Canvas | Q-27f | `ConsultantCanvas.tsx` |
| A-11 | Variant swap limited to the same family, category and profile | BR-51 (G2) | `VariantSelectionPolicy` |
| A-12 | Consultant may change a placement's position, confined to its source Zone since C-02 | BR-51 | `ProjectService.configurePlacement` |
| A-13 | Site adaptation categories: CUTOUT, OBSTRUCTION, DIMENSION_DEVIATION, SURFACE_CONDITION, OTHER | BR-51 | `SiteAdaptation.Category` |
| A-14 | ~~Actual dimensions scale Zone geometry proportionally~~ **Withdrawn by C-03.** No scaling remains. | — | — |
| A-15 | "Copy Reference BOM" pre-fills Actual BOM quantities on Consultant request | §6.5 | `ProjectService.copyReferenceBom` |
| A-16 | ~~Configurable BR-91 counting basis~~ **Closed by OD-Q33**: 3 distinct `skuId`s, reuse permitted. Configuration removed. | — | — |
| A-17 | ~~A Zone may have no Primary~~ **Closed by OD-Q33**: every Zone holds exactly one Primary. | — | — |
| A-18 | ~~Connectors/trims as anchored PRIMARY lines, excluded from counts by anchor~~ **Superseded by OD-C12** (role from Product Truth, same-Zone anchors, PANEL-role counting). The code still implements A-18 until C-12. | BR-93, BR-96a | `BomValidator.checkPrimaryCounts` |
| A-19 | Placeholder CPD with 11 invented parameters (no derivation formula since C-04). Not the production parameter contract. | G3 | `cpd-v1.0.json` |
| A-20 | Illustrative sample catalogue (`db/sampledata`, dev profile only). OPTION sheets use the owner-named ids (C-05). The other SKUs are not Product Truth. | — | `V100__product_sample_data.sql` |
| A-21 | ID formats `DSN-%05d`, `PRJ-%05d`, `TPS-yyyyMMdd-%05d`, `PROT-{cfg}-{epochMillis}` | Not specified | services |
| A-22 | HTTP Basic, stateless; users from configuration | Not specified | `security` |
| A-23 | Actual dimensions limited to (0, 100 000] mm | Not specified | `ProjectService.setDimensions` |
| A-24 | ~~Design placements must lie inside their Zone polygon~~ **Closed**: confirmed as BR-30 by the owner's approval of C-02; applied in Design and Project. | — | — |
| A-25 | TPS section structure and contents | G2 | `TpsDocumentAssembler` |
| A-26 | Draft designs can be deleted | Not specified | `DesignService.delete` |
| A-27 | Default design layout size 4000 × 2800 mm (the example in S3) | Not specified | `DesignService` |

---

## 7. Decision register: classification of ED-01 to ED-13 and open Q items

Classification uses the four categories requested:

- (1) Already specified
- (2) Engineering implementation detail
- (3) Requires architecture approval
- (4) Requires business/contract approval

| Item | Topic | Classification | Current implementation | Required action |
|---|---|---|---|---|
| ED-01 / Q-06 | Modulith version; `{}` semantics | **(1)** declarations specified in §9.3; version semantics verified | 1.4.14; `{}` = none (D-01) | Architecture sign-off to close |
| ED-02 | Coordinate representation | **(3)** | A-01 | Approve or replace |
| ED-03 | Quantization policy | **(3)** | A-01 | Approve or replace |
| ED-04 | Tolerances incl. GR-18 area tolerance | **(3)**, and **(4)** for the area tolerance because it is an acceptance gate (AC-31) | A-01 | Approve or replace |
| ED-05 / ED-06 | Arc chord deviation and subdivision | **(3)** | A-01 | Approve or replace |
| ED-07 / Q-28 | Collinear overlap method | **(2)**, bounded by GR-61 | Split at shared endpoints plus dedup | Architecture review to close |
| ED-08 / Q-22 | Boundary-crossing policy | **(3)** | A-02 | Approve or replace |
| ED-09 / Q-20 | Face-to-Zone cardinality | **(1)**, closed by OD-1.4 | One-to-one | None |
| ED-10 / Q-11 | Engine location and commit | **(3)** | A-01 | Approve or replace |
| ED-11 / Q-29 | Golden test datasets | **(3)** | Developer datasets | Approve datasets |
| ED-12 / Q-24 | Face attribute | **(2)** | One outer cycle per face | Architecture review to close |
| ED-13 / Q-25 | DXF units, transform, selection UI | **(3)**; the UI part touches **(4)** | A-03 | Approve or replace |
| Q-07 | Audit, workflow and notification services | **(4)** | None | Owner decision |
| Q-18 | TPS delivery to external recipients | **(4)** | Download only | Owner decision |
| Q-33a/b, BR-92 | Primary per Zone; counting basis; reuse | **CLOSED by owner decision OD-Q33** (2026-12-04) | Implemented at levels A, B and C | None |
| Q-13 | Product Truth contents | **(4)**, reconcile with G2 | Partial | Supply G2 |
| Q-15 | SKU deletion | **(4)** | A-07 | Supply G2 |
| Q-16 | Publication reference and unpublication | **(4)** | A-05, A-06 | Supply G2 |
| Q-17 | Post-protection behaviour; TPS regeneration | **(4)** | A-08 | Supply G1/G2 |
| Q-27c | Wall geometry ownership | **(4)** | Design owns structure; project owns actuals | Supply G1/G2 |
| Q-27e | Separate BOM approver | **(4)** | A-09 | Supply G1/G2 |
| Q-27f | Actual BOM screen location | **(4)** | A-10 | Supply G1/G2 |
| Q-27h | L-type layout model | **(4)** | A-04 | Supply G1/G2 |
| Q-08 / Q-10 | L3 topology; hosting; India residency | **(3)** | Docker compose only | Infrastructure decision |
| Q-26 | Missing G1, G2, G3; API signatures | Input | — | Supply documents |

---

## 8. Proposed corrective actions (not yet executed)

Group 1 corrects a direct contradiction of a stated rule and needs no new decision. The other groups depend on decisions or inputs.

| # | Action | Fixes | Depends on |
|---|---|---|---|
| **Group 1: direct rule conformance (approved 2026-12-04, all DONE)** | | | |
| C-01 ✅ | Remove `request_subject_id` and `protection_reference` from `tps.tps_document`. The association is held only in `project.project_tps_document`; `TpsDocumentReference` stops returning the project id. | F-01, DR-21, check #4 | — |
| C-02 ✅ | Validate that an actual placement position lies inside its source Zone polygon, as the design module does. | F-02, BR-30, BR-52 | — |
| C-03 ✅ | Remove proportional scaling and the "actual area" column from the TPS. Show design geometry plus stated actual dimensions only. Remove scaling from the 3D view. | F-03, Rule 11 | Reversible if BR-51 later authorizes scaling |
| C-04 ✅ | Remove the invented derived formula `PANEL_AREA_SQM` from the placeholder CPD and code. | F-04 | — |
| C-05 ✅ | Use `ST-PVC-BASE-10` and `ST-PVC-BACK-05` as the OPTION sheets in the dev sample data. | F-10 | — |
| C-06 ✅ | Add the missing tests: API boundary, persistence ownership, migration (identity and delete triggers), storage ownership (`OwnershipGuard`), TPS content (no commercial terms), full authorization matrix, `DxfParser` including POLYLINE, AC-30 (6 faces), AC-04 for VALIDATED/APPROVED, AC-19 activation, AC-20 retired id, AC-21/22 CPD, business separation, rendering input, BOM variance. | F-09 | — |
| C-07 ✅ | Align the repository layout with G4 §3: frontend `src/app` + `modules/*` + `shared/*`; test packages; `application-test.yml`; `infrastructure/internal/{database,events}`; `product/internal/attributes`; `docs/{contracts,data-model,business-workflows,api}`. Decide whether `internal/web` controller packages are acceptable. | F-08 | Architecture confirmation for `internal/web` |
| C-08 ✅ | Verify the Docker image build and compose deployment on a network without TLS interception, and record the result. | N-06 | Environment |
| **Group 2: needs a decision first** | | | |
| C-09 | Data-level permissions (record ownership or team scoping). | N-01, TR-30 | Rule from G2 or the owner |
| C-10 | Product 3D (Mini PLM), with three isolated 3D environments each owning its own state. | F-07, N-02 | Scope confirmation |
| C-11 | Wire CPD control parameters (`DESIGN_PUBLISHED`, `ACTUAL_BOM_PROTECTED`) to workflow gating through the registry. | F-05 | G3 |
| C-12 | Implement OD-C12: Product Truth role (`PANEL` / `SUPPORTING_PRODUCT`) passed to BOM Calculation; PANEL-role counting of BOM lines **and placements** (decision 5); same-Zone anchors; owner-verified role migration; 15 BOM regression tests plus placement tests. | F-06, F-12, F-13 | G2 items G2-R1 to G2-R8 (decision register) |
| C-13 | Replace the placeholder CPD with frozen CPD v1.0 and bind design and project values to CPD codes. | AC-23, AC-41 | G3 |
| C-14 | Apply owner decisions on A-01 to A-27. | §6 | Owner / architecture |
| C-15 | Write API contracts (OpenAPI) in `contracts/api-contracts`. | N-03 | Q-26 signatures |

---

## 9. Outstanding approvals and missing governing inputs

### 9.1 Missing governing inputs (requirements stay NOT AUDITABLE)

| Ref | Document | Authority | Effect while missing |
|---|---|---|---|
| G1 | MVP Business Workflow & Developer Specification v1.0 | Governing functional architecture | Workflow, approver and screen questions (Q-17, Q-27c/e/f/h) cannot be closed; PASS rows are not traced to G1 |
| G2 | Implementation Contract Specification v1.0 | Governing implementation contract | BR-37, BR-51, Q-13, Q-15, Q-16, API signatures, TPS content scope stay NOT AUDITABLE or REQUIRES APPROVAL. The Product Truth role (G2-R1 to G2-R8, OD-C12) must be incorporated before C-12; F-06, F-12 and F-13 stay FAIL until then |
| G3 | Canonical Parameter Dictionary v1.0 (frozen) | Independent implementation contract | Placeholder CPD stays a placeholder; CPD-06 gating, AC-23 and AC-41 persistence ownership cannot be completed |

### 9.2 Outstanding approvals

1. **Architecture approval:** ED-02 to ED-06, ED-08, ED-10, ED-11, ED-13 (values in A-01 to A-03). ED-07, ED-12 and ED-01 need review sign-off.
2. **Architecture confirmation:** `*/internal/web` controller packages (only remaining §5.3 deviation).
3. **Business/contract approval:**
   - A-04 (Q-27h)
   - A-05, A-06 (Q-16)
   - A-07 (Q-15)
   - A-08 (Q-17)
   - A-09 (Q-27e)
   - A-10 (Q-27f)
   - A-11, A-13, A-15 (BR-51)
   - A-21, A-22, A-23, A-25, A-26, A-27
   - Q-07, Q-18
4. **Scope decision:** C-10 (Product 3D and isolation of the three Babylon environments).
5. **Data-level permission rule:** C-09 (TR-30).
