# Report 3 — Requirement Traceability Matrix (L3 v1.4 and G4 v1.0)

| | |
|---|---|
| **Audit date** | 2026-12-05 |
| **Code baseline** | branch `ccr-37d4b53a-m4czd4`, commit `20ba1b1` |
| **Rows** | 292 requirement rows (Sections 3.1–3.13 and 4.1–4.4 of the v1.1 audit), plus new rows N-xx from this audit (Section B) |

## Method

1. **Source rows.** Every requirement row of `docs/compliance/compliance-audit-v1.1.md` Sections 3–4 is carried over
   with its requirement wording and its evidence (file, class, method, schema object and test). That matrix was
   built clause by clause from L3 v1.4 (§2–§15) and G4 (§19.3).
2. **Re-verification on 2026-12-05.** The full backend suite was executed today (146 tests, 0 failures; Report 6).
   Every test cited as evidence below exists and passed in that run. The module dependency graph was recomputed
   from actual imports (Report 2). Rows affected by this audit's new findings are flagged in Section B.
3. **Result mapping** to this audit's mandatory classification:

| v1.1 status | Result here | Approval status |
|---|---|---|
| PASS | PASS | Approved (owner decision), Approved (G4), or Unverified (an L3-only requirement: L3 is "not yet developer-ready" and L1/L2 are not supplied to confirm it) |
| FAIL | FAIL | as above |
| NOT IMPLEMENTED | NOT IMPLEMENTED | as above |
| REQUIRES APPROVAL | **BLOCKED** (implemented on a developer assumption; verification blocked by an open decision) | **Open** |
| NOT AUDITABLE | **BLOCKED** (rule content is in G1/G2/G3, not supplied) | Unverified |

The approval label is assigned from the references in each row (owner decisions, G4 / S2 clauses); a row whose only
source is L3 is labelled *Unverified*, not *Approved*.

4. **Line numbers.** Where a row names a class and method, the line can be located directly; line references for
   every **defect** are given in Report 4.

## Result totals

| Result | Rows |
|---|---|
| PASS | 249 |
| FAIL | 9 |
| NOT IMPLEMENTED | 6 |
| BLOCKED | 28 |

PARTIAL and NOT VERIFIABLE do not occur in the carried-over rows; they appear in Section B. Totals differ slightly from the v1.1 audit §1.5 counts because §5 (governance rules) is excluded here and is assessed in Report 1 §4.

## Section A — Carried-over requirement rows

### 3.1 Governing principles and authorities (L3 §2–§4)

| Req. ID | Requirement | Approval status | Implementation and test evidence | Result |
|---|---|---|---|---|
| BR-01 | One fact → one authoritative owner | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Schema per module (V1–V6). The duplicated TPS association was removed by C-01 (V6). Tested: `tpsSchemaHoldsNoProjectAssociation`. | **PASS** |
| BR-02 | Consuming does not confer ownership | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Consumers use read-only `api` interfaces only (`ProductQueryApi`, `PublishedDesignApi`, `ReferenceBomApi`) | **PASS** |
| BR-03 | Authority ≠ module ≠ workspace ≠ capability ≠ infrastructure | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | 7 modules, 3 authorities; capabilities hold no authority (§2) | **PASS** |
| BR-04 | Mini PLM / CAD / Configurator are scopes, not apps | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | One Spring Boot app (`WallcraftApplication`); one SPA | **PASS** |
| BR-05 | One Product Truth → many designs → many projects | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `design.placement.sku_id` and `project.*.sku_id` are references only | **PASS** |
| BR-06 | One authority per layer | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | URL matrix `security/internal/authorization/AccessRules.java` | **PASS** |
| BR-07 | Geometry = where; business = meaning; Babylon visualizes | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Engine in `design/internal/geometry` with no business types (tested: `BoundaryRulesTest.geometryEngineIsIndependentOfBusinessConcepts`). The scaling in TPS and the 3D view was removed by C-03 (tested: `TpsDocumentAssemblerTest`, babylon-core `rendering.test.ts`). | **PASS** |
| BR-08 | One geometry → one topology → business association → 3D | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `GeometryEngine` → `ZoneAssociation` → `Wall3D` | **PASS** |
| BR-10 | Workflow is fundamentally correct | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Informational | **PASS** |
| BR-11 | Actors connect independently; three application users | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `WallcraftRole {ADMIN, DESIGNER, CONSULTANT}` | **PASS** |
| BR-12 | Customers are not authenticated users | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | No customer role or endpoint | **PASS** |
| BR-13 | TPS shareable with recipients | Open | PDF download only; the delivery mechanism is open (Q-18) | **BLOCKED** |
| DR-01 | No "every module reads/writes DB" | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Schema-per-module; repositories are internal | **PASS** |
| DR-02 | Logical DB ownership per module | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | V1 security, V2 product, V3 design, V4 project, V5 tps; each migration touches only its own schema (checked by grep) | **PASS** |
| TR-01 | Communicate via controlled interfaces | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `api` named interfaces only (verify) | **PASS** |
| DR-10 | Product owns product facts; read-only to others | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `ProductQueryApi` has no mutators | **PASS** |
| DR-11 | Design owns templates, layouts, zones, placements | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `design` schema | **PASS** |
| DR-12 | Reference BOM owned by Design; BOM Calculation cannot modify it | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `design.reference_bom_line`. Only `DesignService.saveReferenceBom` builds lines, from Designer commands. | **PASS** |
| DR-13 | Project owns configuration and actual placement | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `project` schema | **PASS** |
| DR-14 | Actual BOM owned by Project | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `project.actual_bom_line`; written only by `ProjectService` | **PASS** |
| DR-15 | Calculation logic owned by BOM Calculation | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `bomcalculation/internal/*` | **PASS** |
| DR-16 | Project owns protection, eligibility, request, association | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `ProjectService.protect/generateTps`, `project_tps_document` | **PASS** |
| DR-17 | TPS owns assembly, PDF, artifact metadata | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `tps/internal/document`, `tps_document` | **PASS** |
| DR-18 | TPS storage via Infrastructure | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `TpsGenerationService` → `ObjectStorageApi` (owner `TPS`) | **PASS** |
| DR-19 | Security owns auth records | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `security.app_user` | **PASS** |
| DR-20 | Infrastructure: technical config only | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | No infrastructure tables | **PASS** |
| DR-21 | Document identity and association not duplicated | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Association and protection reference held only in `project.project_tps_document`; V6 dropped them from `tps.tps_document`; `TpsDocumentReference` carries no project id (C-01). Tested (integration). | **PASS** |
| AC-25 | Exactly two BOM records, in design and project only | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `design.reference_bom_line`, `project.actual_bom_line`; no other BOM table | **PASS** |

### 3.2 Module structure and repository layout (L3 §5)

| Req. ID | Requirement | Approval status | Implementation and test evidence | Result |
|---|---|---|---|---|
| TR-10 | One deployable backend | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `backend/pom.xml` → `wallcraft.jar` | **PASS** |
| TR-11 | Single Maven module allowed | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Root aggregator plus one module | **PASS** |
| TR-12 | Explicit `api` / `internal` boundary per module | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `@NamedInterface("api")` on every `api` package | **PASS** |
| §5.3 backend packages | Canonical internal packages | Open | All canonical packages present: `product/internal/attributes` and `infrastructure/internal/{database,events}` added (C-07). Remaining deviation: `*/internal/web` controller packages are not in the canonical tree. | **BLOCKED** |
| §5.3 resources | `application.yml`, `application-dev.yml`, `application-test.yml`, `db/migration` | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | All present; tests run with profile `test` (C-07) | **PASS** |
| §5.3 test layout | `architecture/ product/ design/ project/ bomcalculation/ tps/ integration/` | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | All present (C-07); also `infrastructure/` | **PASS** |
| §5.3 frontend | `src/app`, `src/modules/{product,design,project}/…`, `src/shared/…` | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `src/app`; `modules/product/{sku-master,sku-editor,mini-plm}`, `modules/design/{designer-canvas,design-library,mini-cad}`, `modules/project/{consultant-canvas,project-configuration,actual-bom,tps}`; `shared/{api,components,types}` (C-07). `mini-plm` holds no implementation (N-02). | **PASS** |
| §5.3 babylon | `babylon/babylon-core/src/{engine,camera,materials,lighting,assets,geometry,rendering}` | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Present | **PASS** |
| §5.3 contracts | `api-contracts/`, `parameter-dictionary/`, `architecture-contracts/` | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Folders exist; `api-contracts` and `architecture-contracts` are empty (N-03); the CPD is a placeholder | **NOT IMPLEMENTED** |
| §5.3 docs | `architecture/ contracts/ decisions/ data-model/ business-workflows/ api/` | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | All present (C-07). `business-workflows/` states that G1 is not supplied and documents no governing workflow. | **PASS** |
| §5.3 docker | `Dockerfile`, `docker-compose.yml` | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Image built and container started healthy against PostgreSQL (C-08, §4.5). MinIO/S3 path not run. | **PASS** |

### 3.3 Product module (L3 §6.1, §13.1)

| Req. ID | Requirement | Approval status | Implementation and test evidence | Result |
|---|---|---|---|---|
| BR-20 | Permanent identity is `skuId` | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `product.sku.sku_id` PK (V2) | **PASS** |
| BR-21 | One stable `skuId` per SKU | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Unique identity tuple plus PK | **PASS** |
| BR-22 | `skuId` never reused | Open | Delete = retire (`SkuService`); DB trigger blocks DELETE (V2). The mechanism itself (soft retire) is open under Q-15. | **BLOCKED** |
| BR-23 | Editing does not change identity | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `SkuService.update`. Tested: `WallcraftFlowIntegrationTest.productTruthRules` | **PASS** |
| BR-24 | Activation does not change identity | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `PUT /skus/{id}/status` changes only `status`. Tested: `activationAndRetirementKeepIdentity`. | **PASS** |
| BR-25 | No SKU version identity | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | No version column or table | **PASS** |
| BR-80 / 81 / 82 / 83 | Stable `skuId`, `designId`, `configurationDesignId`; source traceability | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | PKs; `project_configuration.source_design_id` and `source_publication_reference` | **PASS** |
| BR-84 | Publication references provide traceability | Open | `design_template.publication_reference` = `{designId}-P{n}`. The format and content are open (Q-16). | **BLOCKED** |
| BR-85 | No SKU versioning | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | None | **PASS** |
| BR-86 / BR-44 | No design-version identity or table | Open | No version table. **However**, `publication_count` and the `-P{n}` suffix could be read as a version counter (A-05). | **BLOCKED** |
| BR-87 | No BOM identity or revision history | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Lines keyed by owner id + line number; no revision table | **PASS** |
| BR-87a | `skuId` never silently mutated | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Service guard plus DB trigger `prevent identity change` (V2) | **PASS** |
| BR-87b | Identity-attribute edit blocked | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `SkuService.update`. Tested (`productTruthRules`) | **PASS** |
| BR-88 | `skuId = FAMILY-CATEGORY-PROFILE-VARIANT` | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `SkuIdentity`; DB CHECK constraint on the pattern (V2) | **PASS** |
| BR-89 | No separate SKU code | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | None | **PASS** |
| AC-19 | Edit / activation keeps `skuId`; no version | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Edit and activation tested | **PASS** |
| AC-20 | Retired `skuId` not reissued | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Tested: retire, then re-create the same identity → 409 | **PASS** |
| AC-32 | New SKU follows the pattern; no code or version stored | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Integration test | **PASS** |
| AC-40 | No code path mutates `skuId` | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Inspection plus trigger | **PASS** |
| AC-42 | Identity edit blocked; nothing saved | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Integration test | **PASS** |
| Product Truth contents (Q-13) | Full attribute list per G2 | Unverified (G1/G2/G3 not supplied) | Attributes implemented: dims, coverage, finish, colour, material, technical specs, image. Not implemented: finish master, product geometry definition. | **BLOCKED** |
| Admin workspace capabilities (L3 §11.1) | Create, edit, activate/deactivate, delete, spec management | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Screens 1–2; "delete" = retire (Q-15) | **PASS** |

### 3.4 Design module (L3 §6.2)

| Req. ID | Requirement | Approval status | Implementation and test evidence | Result |
|---|---|---|---|---|
| BR-30 | Placement belongs to Zone, not Layout | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `design.placement.zone_id` FK; position inside the Zone enforced in Design and, after C-02, in Project. Tested (unit plus integration). | **PASS** |
| BR-31 | Layout represents the design area | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `design.layout` (width, height) | **PASS** |
| BR-32 | Zones are created from existing dividing geometry | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Zones only from `ZoneAssociation.associate(validatedGeometry)` | **PASS** |
| BR-33 / 34 / 35 | Zone contains placements; each placement references a SKU; design references many SKUs | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Schema plus `SkuAssociationValidator` | **PASS** |
| BR-36 | Published designs reusable across projects | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `PublishedDesignApi`. Tested. | **PASS** |
| BR-37 | Approved geometric validation rules (G2) | Unverified (G1/G2/G3 not supplied) | — | **BLOCKED** |
| Reference BOM (S2 §5.4) | Designer-owned, manually authored | Approved (G4) | Lines only from `PUT /reference-bom` commands; no geometry-derived path | **PASS** |
| BR-40 | `designId` stable | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | PK; never regenerated | **PASS** |
| BR-41 | Publication reference gives traceability | Open | See BR-84 | **BLOCKED** |
| BR-42 | Published designs consumable by Project | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `PublishedDesignApi.getPublished`. Tested. | **PASS** |
| BR-43 | Consultant cannot modify the source design | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | No consultant route to `/api/design/**` except library GET. Tested (AC-03). | **PASS** |
| Save ≠ Publish (S2 §5.6) | Separate actions | Approved (G4) | `DRAFT` → `publish` endpoint; publication blockers | **PASS** |
| Published = read-only | Mandatory check #6 | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `DesignService.editable` → 409. Tested. | **PASS** |
| Unpublication effect | How unpublishing affects existing projects | Open | Projects keep their snapshot; copy and variance become unavailable (A-06) | **BLOCKED** |
| Draft deletion | Not mentioned in the sources | Open | `DELETE /designs/{id}` for drafts (A-26) | **BLOCKED** |
| Designer workspace (L3 §11.1) | DXF import, layout, zones, placements, SKU selection, Reference BOM, publication, library | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Screens 3–4 | **PASS** |

### 3.5 Project module (L3 §6.3)

| Req. ID | Requirement | Approval status | Implementation and test evidence | Result |
|---|---|---|---|---|
| Identity (S2 §6.3) | `configurationDesignId`; retains source design and publication reference | Approved (G4) | `project_configuration`. Tested (AC-27). | **PASS** |
| BR-50 | Project owns dims, finishes, variants, adaptations, placements, states, Actual BOM | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `project` schema | **PASS** |
| BR-51 | Adapt only within approved rules (G2) | Unverified (G1/G2/G3 not supplied) | Rules not supplied. Implemented by assumption: A-11 to A-15. | **BLOCKED** |
| BR-52 | Consultant cannot create or modify layout/zone topology | Approved (owner decision) | No zone, layout or placement create/delete endpoint under `/api/project`; zones are snapshots; placement position confined to its source Zone (C-02); every Zone keeps one Primary (OD-Q33 level C). Tested. | **PASS** |
| Actual BOM (S2 §6.5) | Consultant-owned, manually prepared | Approved (G4) | Save, preview and copy endpoints; quantities are explicit | **PASS** |
| Reference → Actual copy | Not specified | Open | `copy-reference` pre-fills explicit quantities on Consultant request (A-15) | **BLOCKED** |
| Lifecycle (S2 §6.6) | PREPARE → VALIDATE → APPROVE → PROTECT | Approved (G4) | `ActualBomState`; `ProjectService.validate/approve/protect`. Tested. | **PASS** |
| BR-55 | Only PROTECTED is eligible for TPS | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `ProjectService.generateTps` → 409. Tested for PREPARED. | **PASS** |
| BR-56 | Protection decision belongs to Project | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `ProjectService.protect` | **PASS** |
| Post-PROTECT (Q-17) | Not defined | Open | Reopen refused (409); TPS can be regenerated repeatedly (A-08) | **BLOCKED** |
| Approver (Q-27e) | Separate approver open | Open | The same Consultant prepares and approves (A-09) | **BLOCKED** |
| Actual BOM screen (Q-27f) | Canvas vs separate interface open | Open | Editor embedded in the Consultant Canvas (A-10) | **BLOCKED** |
| AC-03 | Source design unchanged; source refs retained | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Integration test | **PASS** |
| AC-27 | Project holds source refs | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Integration test | **PASS** |
| Consultant workspace (L3 §11.1) | Selection, instantiation, dims, finish/variant, adaptations, placement, Actual BOM, validate/approve/protect, TPS | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Screens 5–7 | **PASS** |

### 3.6 Placement and BOM classification (L3 §6.4)

| Req. ID | Requirement | Approval status | Implementation and test evidence | Result |
|---|---|---|---|---|
| BR-90 | One Primary per Zone | Approved (owner decision) | Maximum one Primary **placement** per Zone, same `skuId` included (OD-Q33 clarification). Enforced at placement, publication and project. Tested: `PlacementRulesTest.OdQ33PlacementCardinality` cases 1–7, `ActualPlacementRulesTest` case 8, integration. **F-13:** every PRIMARY placement is counted, connectors and trims included; OD-C12 decision 5 requires PANEL-role placements only. | **FAIL** |
| BR-91 | Max 3 Primary SKUs per Layout | Approved (owner decision) | At most 3 **distinct** Primary `skuId`s per Layout (OD-Q33), enforced at placement, publication, project configuration and BOM validation. Tested. **F-13 / F-12:** connector and trim SKUs are counted; OD-C12 decisions 4–5 require PANEL-role SKUs only. | **FAIL** |
| BR-92 | Primary reuse across Zones | Approved (owner decision) | Permitted (OD-Q33, closed). Tested: `levelA_reuseOfAPrimarySkuAcrossZonesIsPermitted`, integration (Z2 reuses Z1's Primary). | **PASS** |
| Q-33a / OD-Q33 | Every Zone holds exactly one Primary; no empty Zone in a published design | Approved (owner decision) | `PlacementRules.completeness` at publication (level B); `ActualPlacementRules` (level C). Tested: integration test blocks publication with an OPTION-only Zone and an empty Zone. **F-13:** a Zone holding only a connector or trim placement passes; OD-C12 decision 5 requires a PANEL-role placement. | **FAIL** |
| BR-93 | PRIMARY; connectors and trims are child BOM items | Approved (owner decision) | Decided by OD-C12: PRIMARY with Product Truth role `SUPPORTING_PRODUCT`. Not implemented: no role attribute yet (blocked on G2). | **NOT IMPLEMENTED** |
| BR-94 | OPTION includes lighting and the ST-PVC-BASE-10 / ST-PVC-BACK-05 sheets | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Dev sample data uses `ST-PVC-BASE-10` and `ST-PVC-BACK-05` as OPTION (C-05). Tested. | **PASS** |
| BR-95 | ADD-ON requires PRIMARY; independent of OPTION | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `BomValidator.checkCombination` | **PASS** |
| BR-96 | PrimaryAnchorID = line → owning Primary | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `primary_anchor_line_no`; `BomValidator` anchor checks | **PASS** |
| BR-96a | Connectors, trims and OPTION carry the anchor | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | OPTION enforced (`ANCHOR_REQUIRED`). Connectors and trims cannot be identified, so their anchor is not enforced (F-06). Anchor alone is used as proof of child status (F-12). See OI-C12. | **FAIL** |
| BR-96b | Independent ADD-ON not forced to anchor | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | No anchor required for ADD_ON. Unit test. | **PASS** |
| BR-96c | Anchor is not a SKU, BOM or geometric identity | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Line number within the same BOM | **PASS** |
| BR-97 | Installation Products are not a 4th class | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `installation_product` flag; classification null. Unit test. | **PASS** |
| BR-98 | Line class must be permitted by Product Truth | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `CLASSIFICATION_NOT_PERMITTED`. Unit test. | **PASS** |
| BR-99 | Design and Project record usage only; BOM Calculation persists none | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | No classification mutators outside `product` | **PASS** |
| BR-100 | P, P+O, P+A, P+O+A valid; others invalid | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Unit tests (`BomValidatorTest`) | **PASS** |
| BR-101 | Checked at Zone, Layout and BOM level | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `checkCombination` at three levels; zone scope = layout + zone. Unit test. | **PASS** |
| OD-Q33 BOM | One PRIMARY **panel** BOM line per Zone, any quantity; not the authority for Zone completeness | Approved (owner decision) | The line count is implemented and tested (`BomValidatorTest.OdQ33BomLineCardinality`). **Defect F-12:** a second panel line carrying a PrimaryAnchorID is treated as a child and escapes the count, so two different Primary panels can exist in one Zone. Enforcement is therefore **not fully compliant**. The owner decision is unaffected. | **FAIL** |
| BR-102 | Enforced by design on save and by project on prepare and approve | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `DesignService.saveReferenceBom`, `ProjectService.saveActualBom/validate/approve`. Integration test. | **PASS** |
| BR-103 | BOM Calculation validates and reports only | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Returns `BomCalculationResult`; immutable records; no persistence | **PASS** |
| BR-104 | TPS consumes only protected, approved Actual BOM | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | See BR-55 | **PASS** |
| AC-33 | Second Primary in a Zone rejected | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Integration test (422) | **PASS** |
| AC-34 | ≤ 3 Primary per Layout | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Unit test | **PASS** |
| AC-35 | Anchors per BR-96 | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | See BR-96a | **FAIL** |
| AC-36 | Combination validity at 3 levels | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Unit tests | **PASS** |
| AC-37 | Non-permitted class refused | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Unit test | **PASS** |
| AC-38 | No public API changes permitted class outside product | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Inspection of all `api` packages | **PASS** |
| AC-39 | Installation Product not a 4th class | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Unit test | **PASS** |
| AC-43 | Invalid Reference BOM rejected on save | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Integration test (422) | **PASS** |
| AC-44 | Invalid Actual BOM rejected on prepare and approve | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Save path tested; approve re-validates by inspection | **PASS** |
| AC-45 | Violations reported; no mutation | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Inspection | **PASS** |

### 3.7 BOM Calculation module (L3 §7.1)

| Req. ID | Requirement | Approval status | Implementation and test evidence | Result |
|---|---|---|---|---|
| Packages | `calculation`, `comparison`, `validation`, `variance` | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Present | **PASS** |
| Interaction (S2 §7.4) | Immutable request DTO in; results to caller | Approved (G4) | `BomCalculationRequest` record with `List.copyOf` | **PASS** |
| §7.5 a–d | No dependency on product, design or project persistence; no repository access | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | 0 repository, entity or JDBC references in `bomcalculation` | **PASS** |
| §7.5 e–f | Owns no BOM persistence | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | No schema (L3 §10.1) | **PASS** |
| §7.5 g | Does not change quantities | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | No mutators; results are new objects | **PASS** |
| §7.5 h–i | Does not approve or protect | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Lifecycle only in `project` | **PASS** |
| §7.5 j | No quantities from geometry | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | No geometry input in the request DTO | **PASS** |
| §7.5 k | No unapproved quantity formulas | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Totals are sums of explicit inputs only (`BomTotals`). See F-04 for the CPD derived parameter (product side). | **PASS** |
| DR-15 | Owns calculation logic | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | — | **PASS** |
| AC-07 | Quantities unchanged after a call | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Structural (immutable DTOs); no dedicated test | **PASS** |

### 3.8 TPS module (L3 §7.2)

| Req. ID | Requirement | Approval status | Implementation and test evidence | Result |
|---|---|---|---|---|
| Packages | `generation`, `document`, `validation`, `storage` | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Present | **PASS** |
| Request (S2 §8.3) | Project identity, source design, publication ref, approved config, actual placement, protected BOM snapshot, protection ref | Approved (G4) | `TpsGenerationRequest` fields | **PASS** |
| Sequence (S2 §8.4) | 9 steps | Approved (G4) | `ProjectService.generateTps` → `TpsGenerationService` (validate, render, store, return reference) | **PASS** |
| TR-20 / TR-21 | Project → TPS only | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `tps` imports nothing from `project` (grep: 0) | **PASS** |
| TR-22 | No access to project tables | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | No FK or query into `project`; verify | **PASS** |
| TR-23 | Data via request contract | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | — | **PASS** |
| BR-60 | Project verifies protection first | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `generateTps` state check | **PASS** |
| BR-61 | TPS validates technically only | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `TpsRequestValidator` | **PASS** |
| Title (S2 §8.7) | Exact official title | Approved (G4) | `TpsGenerationApi.OFFICIAL_TITLE`; printed as the PDF title. Integration test. | **PASS** |
| BR-62 | Technical production and installation info | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Sections: identification, layouts and zones, placements, protected BOM, products, adaptations, installation notes | **PASS** |
| BR-63 | No prices, labour, freight, discounts, margins, GST, payment | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | No such field in any contract or schema. Tested: `TpsDocumentAssemblerTest.containsNoCommercialContentOutsideTheExclusionStatement`, `.requestContractHasNoCommercialField`. | **PASS** |
| TPS content scope | Exact required sections (G2) | Open | The section set was chosen by the developer (A-25) | **BLOCKED** |
| Actual Zone area / scaled drawing | No derived geometry in TPS | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Removed (C-03): published geometry drawn unscaled, actual dimensions stated only. Tested (unit plus PDF text). | **PASS** |
| AC-04 | TPS refused before PROTECTED | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Tested in PREPARED, VALIDATED and APPROVED | **PASS** |
| AC-05 | TPS gets only an immutable DTO | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Structural plus verify | **PASS** |
| AC-06 | Title and no commercial content | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Exact title and content tested | **PASS** |

### 3.9 Security and Infrastructure (L3 §8)

| Req. ID | Requirement | Approval status | Implementation and test evidence | Result |
|---|---|---|---|---|
| Actor permissions (S2 §9.3) | Admin: product. Designer: design plus product reads. Consultant: project plus product and design reads. | Approved (G4) | `AccessRules` matrix. Integration test `accessMatrixIsEnforced` (subset). | **PASS** |
| AC-08 | No customer or manufacturing login | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Roles enum has three values | **PASS** |
| TR-30 | Distinguish authentication, role, ownership, module access and **data-level** permissions | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Authentication, role and module access are present; no data-level (per-record) permission (N-01) | **NOT IMPLEMENTED** |
| BR-70 / AC-09 | Read permission ≠ modify | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `GET /api/product/**` for all roles, writes ADMIN only. Tested for one write path. | **PASS** |
| TR-31 | Business modules validate their own commands | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Validation in `*Service` | **PASS** |
| TR-32 / TR-40 / TR-41 | Central enforcement; no dependency on security internals | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `SecurityConfiguration`; modules use only Spring's `SecurityContextHolder`; verify passes | **PASS** |
| TR-42 | Infrastructure and Security do not depend on business modules | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `{}` declarations; verify | **PASS** |
| Infrastructure packages | `database`, `storage`, `pdf`, `events`, `configuration`, `observability` | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | All present (C-07). `database` and `events` document that Spring Boot auto-configuration and synchronous APIs are used; neither holds business logic. | **PASS** |
| Infrastructure boundaries (S2 §10.3) | Owns no business data, no decisions, no calculations | Approved (G4) | Storage, PDF, SPA forwarding and correlation IDs only | **PASS** |
| Authentication mechanism | Not specified | Open | HTTP Basic plus bootstrap users (A-22) | **BLOCKED** |
| Shared services (Q-07) | Audit, workflow, notification | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Not present (N-05) | **NOT IMPLEMENTED** |

### 3.10 Dependency, API and persistence rules (L3 §9–§10)

| Req. ID | Requirement | Approval status | Implementation and test evidence | Result |
|---|---|---|---|---|
| §9.2 #1–#11 | Prohibited dependencies | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Verify passes; declarations in §2 | **PASS** |
| Circular / cross-repository / cross-entity / cross-mutation | Prohibited | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Verify; no foreign keys across schemas | **PASS** |
| §9.3 | Declaration for every module; `@NamedInterface("api")` on every `api` package | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | §2.1 | **PASS** |
| TR-43 | BOM Calculation and TPS do not depend on input providers | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | §2.2 | **PASS** |
| TR-50 | Only necessary public interfaces | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `api` packages contain the §9.5 types; `security.api` is empty | **PASS** |
| TR-51 | Immutable DTOs | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Java records throughout `api` | **PASS** |
| TR-52 | No JPA entities across modules | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | No `@Entity` in any `api` package | **PASS** |
| TR-53 | No exposed repositories | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Repositories in `internal/persistence` | **PASS** |
| TR-54 | No direct modification by another module | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | No mutating `api` methods except `TpsGenerationApi.generate` (the approved Project → TPS call) and `ObjectStorageApi` (owner-guarded) | **PASS** |
| TR-55 | Business commands validated by the owning module | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | — | **PASS** |
| TR-56 | Explicit request and response contracts | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Records; REST DTOs | **PASS** |
| TR-57 / TR-58 | Events only where appropriate; no bypass | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | No application events used | **PASS** |
| §9.5 | Published API types | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | All listed types present with the exact names | **PASS** |
| API signatures beyond §7.2 | Not supplied (Q-26) | Unverified (G1/G2/G3 not supplied) | Method signatures chosen by the developer | **BLOCKED** |
| DR-30 – DR-34 | Entities and repositories owned per module; no shared entities; no cross writes | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Verify; schema per module | **PASS** |
| DR-35 | Ownership documented | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `docs/architecture/README.md`; no `docs/data-model/` | **PASS** |
| DR-36 | Flyway central | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `spring.flyway`; `db/migration` V1–V5 | **PASS** |
| DR-37 | Migrations respect ownership | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Each file touches one schema (grep evidence in §3.1) | **PASS** |
| §10.1 | Five schemas; BOM Calculation has none | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | V1–V5 | **PASS** |
| DR-40 – DR-45 | Storage ownership per module | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `ObjectStorageApi.StorageOwner` prefixes plus `OwnershipGuard` (caller-package check) | **PASS** |
| DR-46 | No modification of another module's objects | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `OwnershipGuard`. Tested: `OwnershipGuardTest`. | **PASS** |
| DR-47 | Storage is not a business database | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Files only; metadata in owner schemas | **PASS** |
| TR-02 | Storage separation | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Separate prefixes per owner | **PASS** |
| TR-03 | Processing is not a module | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Geometry in `design/internal/geometry`; PDF in infrastructure | **PASS** |
| TR-04 | India-resident backups and DR | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Deployment concern (N-04, Q-10) | **NOT IMPLEMENTED** |

### 3.11 Frontend and Babylon.js (L3 §11)

| Req. ID | Requirement | Approval status | Implementation and test evidence | Result |
|---|---|---|---|---|
| Seven screens (S2 §16.5) | Screens 1–7 | Approved (G4) | `frontend/src/pages/**`; Playwright walk-through (manual) | **PASS** |
| No customer login | — | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Login only for three roles | **PASS** |
| Frontend mirrors authorities | Route guard per role | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `App.tsx` `RequireRole` | **PASS** |
| Shared stateless library | `@wallcraft/babylon-core` | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `babylon/babylon-core` | **PASS** |
| Babylon Core MUST NOT own business items | SKU, Product, Design, Project, BOM, pricing, persistence, APIs, lifecycle | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | grep: no `fetch`, `/api/`, BOM or price references in `babylon-core/src` | **PASS** |
| Babylon Core provides only rendering utilities | Engine, camera, lighting, materials, assets, mesh, geometry visualization | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Present. `geometry/polygon.ts` also exports `contains()`, which is unused but could be misused for validation. | **PASS** |
| Product 3D (Mini PLM) | Isolated environment | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Missing (N-02) | **NOT IMPLEMENTED** |
| Design 3D (Mini CAD) | Isolated environment | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `components/Wall3D` used by the Designer Canvas | **PASS** |
| Project 3D (Mini Configurator) | Isolated environment | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Same shared component as Design 3D (F-07) | **FAIL** |
| Each environment owns its own state | — | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Not isolated (F-07) | **FAIL** |
| AC-15 | Babylon consumes only validated geometry | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `renderWall` takes backend zone polygons and renders them unscaled. Tested: babylon-core `rendering.test.ts`. | **PASS** |
| L3 §11.3 / S3 §14.2 | Engine independent of rendering | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `design/internal/geometry` has no frontend coupling | **PASS** |

### 3.12 Geometry Processing Engine / DCEL (L3 §12, reproducing S3 v1.1)

| Req. ID | Requirement | Approval status | Implementation and test evidence | Result |
|---|---|---|---|---|
| GR-01 | Face ≠ Zone ≠ Placement ≠ SKU | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `ValidatedGeometry.FaceResult` (geometry) vs `zone/Zone` (business) | **PASS** |
| GR-02 | Rectangular layouts | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `GeometryEngine` stage 1 builds four boundary segments | **PASS** |
| GR-03 / GR-04 | Origin bottom-left; mm; X width, Y height | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `GeometryInput`; `PrecisionModel` | **PASS** |
| GR-05 | Straight wall = one layout | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `WallType.STRAIGHT(1)` | **PASS** |
| GR-06 | L-corner = separate rectangular layouts | Open | `WallType.L_CORNER(2)`; the model is open under Q-27h (A-04) | **BLOCKED** |
| GR-07 / GR-08 | 1–5 zones | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `ZoneAssociation.MAX_ZONES`; ≥ 1 by construction | **PASS** |
| GR-09 / GR-10 | Zone ↔ one bounded face; infinite face never a zone | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `ZoneAssociation.associate` uses bounded faces only | **PASS** |
| GR-11 | Designer selects existing DXF geometry | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Geometry API accepts `entityIds` of the uploaded DXF only | **PASS** |
| GR-12 | No manual dividing lines | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | No coordinate-input endpoint | **PASS** |
| GR-13 – GR-16 | Strict one-to-one; none unassigned; no infinite zone | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `ZoneAssociation.check/associate` | **PASS** |
| GR-17 | More than 5 faces rejected | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `ZoneAssociation.check`. Tested: `ZoneAssociationTest.sixFacesAreRejected`; re-checked at publication. | **PASS** |
| GR-18 | Σ zone area = layout area within tolerance | Open | `ZoneAssociation` Stage B; tolerance = 1 mm² (ED-04, A-01) | **BLOCKED** |
| GR-20 / GR-65 | `h.next = predecessor_CCW(h.twin)`; reciprocal prev | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `GeometryEngine` stage 11; validator T4–T6 | **PASS** |
| GR-30 – GR-33 | Boundary always included plus selected DXF; integrated before DCEL | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Stages 1–2 | **PASS** |
| GR-31 | LINE, LWPOLYLINE, POLYLINE, ARC | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `dxf/DxfParser`. Tested: `DxfParserTest` (including POLYLINE). | **PASS** |
| GR-35 | Normalization to mm; transformation; reject invalid coordinates; deterministic | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Stage 3: unit factor, origin offset, non-finite and range rejection. Tested. | **PASS** |
| GR-36 | Precision model explicitly defined | Open | `PrecisionModel` defines representation, quantization, tolerances and predicates; **values are developer defaults** (ED-02 to ED-04) | **BLOCKED** |
| GR-37 | No independent snapping across stages | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Single quantization at stage 3; exact integer predicates afterwards | **PASS** |
| GR-40 – GR-42 | Arcs linearized under defined limits; same pipeline | Open | `ArcApproximation` (0.5 mm chord, 10° step, endpoints preserved). Limits are ED-05/06 (A-01). Tested. | **BLOCKED** |
| GR-45 / VR-01 | No half-edges before planarization; planarization output conditions | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `Noder` runs before DCEL construction; zero-length, duplicate and overlap handling. Tested. | **PASS** |
| Intersection table (8 cases) | Proper crossing, endpoint touch, endpoint merge, T-junction, collinear overlap, duplicates, near-coincident, multi-meet | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `Noder`. Tests: `properCrossing…`, `endpointTouching…`, `tJunction…`, `collinearOverlap…`, `duplicateSegments…`, `nearlyCoincident…`, `multipleSegmentsMeeting…` | **PASS** |
| Containment policy / GR-48 | Outside rejected; no silent clipping | Open | Stage 3 containment check. Tested. Crossing-boundary handling is ED-08 (A-02). | **BLOCKED** |
| GR-50 / GR-51 | One vertex per distinct point; equivalent endpoints share a vertex | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Stage 7 registry keyed by quantized point | **PASS** |
| GR-55 / GR-56 | Two half-edges per edge; reciprocal twins | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Stages 8–9; validator T1–T3; H = 2E asserted in tests | **PASS** |
| GR-60 / GR-61 | Deterministic CCW sort with robust predicates; ambiguous collinear configurations rejected | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `compareCcw` uses an exact cross product; `AMBIGUOUS_ROTATION` | **PASS** |
| Stage 12 | Face extraction with reassignment rejection | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `GeometryEngine` stage 12 | **PASS** |
| GR-70 | One simple cycle per bounded face; holes, dangling edges and disconnected parts rejected | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Validator T12; connectivity check. Tests: `danglingEdge…`, `floatingClosedShape…` | **PASS** |
| GR-75 – GR-77 | Infinite face = exterior, CW; identified by orientation, boundary and incidence, not area alone | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Stage 13 (half-edge leaving (0,0) along +y); stage 14 checks CW orientation and that the infinite face follows the boundary | **PASS** |
| T1 – T12 | Structural validation | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `DcelValidator` codes T1–T12. Exercised on every valid run; **no test injects a corrupted DCEL**. | **PASS** |
| VR-10 | Geometric validation | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `DcelValidator` stage 16 | **PASS** |
| VR-11 | Edge incidence (internal and boundary) | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | T10, T11 | **PASS** |
| VR-20 / VR-21 | Euler with undirected E; combined with other checks | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Validator; tests assert V − E + F = 2 and H = 2E | **PASS** |
| Stage A / VR-30 | Σ bounded area = layout area; no gaps, overlaps or out-of-layout faces; coverage; adjacency | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `validateAreaAndPartition` | **PASS** |
| §12.11 | Opposite-face O(1); adjacency enumeration O(k); infinite face excluded | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `FaceResult.adjacentFaces` excludes infinite | **PASS** |
| §12.12 | Single-process, deterministic | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Synchronous in-process; SHA-256 fingerprint. Tested (`deterministic`). | **PASS** |
| GR-80 / AC-11 | Atomic; nothing released on failure | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `GeometryRejectedException` thrown before `ZoneAssociation` and before any write | **PASS** |
| GR-81 / GR-82 | Engine builds candidates only; persists no zones, placements, SKUs or BOM | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | The engine has no repositories; `DesignService` persists zones (ED-10, A-01) | **PASS** |
| ED-10 | Where the engine runs and what "commit" writes | Open | Backend, in-process; zones plus fingerprint persisted in `design` (A-01) | **BLOCKED** |
| AC-10, AC-12, AC-13, AC-14, AC-16 | Engine acceptance | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `GeometryEngineTest` (Normal, Degenerate, Invalid, deterministic) | **PASS** |
| AC-26 | No BOM quantity from geometry | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | No code path from geometry to any BOM line | **PASS** |
| AC-28 | Golden datasets (ED-11) | Open | The developer's datasets pass; ED-11 datasets are not approved | **BLOCKED** |
| AC-29 | N faces → N zones, one-to-one | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Integration test (3 zones) | **PASS** |
| AC-30 | More than 5 faces rejected | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Tested (`ZoneAssociationTest`) | **PASS** |
| AC-31 | Zone area sum within tolerance | Open | Implemented; tolerance pending ED-04 | **BLOCKED** |

### 3.13 Canonical Parameter Dictionary (L3 §13.2)

| Req. ID | Requirement | Approval status | Implementation and test evidence | Result |
|---|---|---|---|---|
| G3 content | Frozen CPD v1.0 definitions | Unverified (G1/G2/G3 not supplied) | `contracts/parameter-dictionary/cpd-v1.0.json` is a **placeholder written by the developer** | **BLOCKED** |
| CPD-01 – CPD-04 | Type, required, nullable, persistenceOwner per parameter | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `ParameterRegistry.load` validates all four | **PASS** |
| CPD-05 / AC-21 | Derived parameters protected | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `TechnicalSpecificationPolicy` rejects derived input. Tested: `ParameterRegistryTest.derivedParameterCannotBeInput`. | **PASS** |
| CPD-06 / AC-24 | Control parameters gate workflow | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Not wired to the registry (F-05) | **FAIL** |
| CPD-07 / CPD-08 / AC-22 | One registry; invalid definition rejected at load | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Tested: `ParameterRegistryTest` (3 cases) | **PASS** |
| CPD-09 | No geometry-to-BOM calculation | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | None | **PASS** |
| Invented derived parameter | No unapproved formula | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `PANEL_AREA_SQM` and its formula removed (C-04). Tested. | **PASS** |
| AC-23 / AC-41 | Values persisted only by `persistenceOwner` | Unverified (G1/G2/G3 not supplied) | Design and project values are stored in their own schemas but are not bound to CPD codes; cannot be verified until G3 arrives | **BLOCKED** |

### 4.1 Mandatory architecture checks (S2 §19.3)

| Req. ID | Requirement | Approval status | Implementation and test evidence | Result |
|---|---|---|---|---|
| 1 | No circular dependencies | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `modules.verify()` | **PASS** |
| 2 | No unauthorized internal access | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `modules.verify()` | **PASS** |
| 3 | No cross-module repository access | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `modules.verify()` (repositories are internal) | **PASS** |
| 4 | No duplicate ownership | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | C-01; tested | **PASS** |
| 5 | No unauthorized Product Truth mutation | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | No write API outside product; ADMIN-only writes; trigger | **PASS** |
| 6 | No modification of published Design Truth | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Integration test (409) | **PASS** |
| 7 | No unauthorized Actual BOM mutation | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Writes only in `ProjectService` when PREPARED. Integration test (409 when locked). | **PASS** |
| 8 | No TPS before protection | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Integration test | **PASS** |
| 9 | TPS has no project repository access | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Verify plus grep | **PASS** |
| 10 | BOM Calculation does not mutate BOMs | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Structural (immutable DTOs, no persistence: `BoundaryRulesTest.bomCalculationHasNoPersistence`); `VarianceCalculatorTest` asserts inputs unchanged | **PASS** |
| 11 | Babylon Core has no business persistence | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Automated: babylon-core `rendering.test.ts` boundary checks | **PASS** |
| 12 | Dependencies declared and verified | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | §2 | **PASS** |
| 14.1 | `ArchitectureTest` with `modules.verify()` in the build | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `ArchitectureTest.verifiesModuleStructure` runs in `mvn test` | **PASS** |
| AC-01 | Verify passes | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | — | **PASS** |
| AC-17 / AC-18 | Violations fail the build | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Inherent to verify; **no negative test** | **PASS** |

### 4.2 AC-02 and others not listed above

| Req. ID | Requirement | Approval status | Implementation and test evidence | Result |
|---|---|---|---|---|
| AC-02 |  | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `ProductQueryApi` is read-only; no other module holds product repositories | **PASS** |

### 4.3 Required test categories (S2 §19.2)

| Req. ID | Requirement | Approval status | Implementation and test evidence | Result |
|---|---|---|---|---|
| Architecture |  | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `ArchitectureTest` (4 tests) | **PASS** |
| API boundary |  | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `BoundaryRulesTest` (3 API rules) | **PASS** |
| Product (SKU ownership, lifecycle) |  | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `product/…/ParameterRegistryTest`; integration tests for identity, activation, retirement and DB triggers | **PASS** |
| Design (geometry, publication) |  | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Geometry unit tests; publication only in integration | **PASS** |
| Project (configuration, adaptations) |  | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `project/…/ActualPlacementRulesTest`; integration flow | **PASS** |
| BOM (calculation, comparison) |  | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `BomValidatorTest`, `VarianceCalculatorTest` | **PASS** |
| TPS (protected input, generation) |  | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `tps/…/TpsDocumentAssemblerTest`; integration (AC-04 in three states, PDF text) | **PASS** |
| Authorization |  | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | 25-case role matrix (`roleMatrix`) | **PASS** |
| Persistence (ownership) |  | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `PersistenceOwnershipTest`, `BoundaryRulesTest.entitiesAndRepositoriesAreModuleInternal`, C-01 schema check | **PASS** |
| Integration |  | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `WallcraftFlowIntegrationTest` | **PASS** |
| Migration |  | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `PersistenceOwnershipTest`; `databaseEnforcesIdentityAndRetirement` (V2 triggers); V6 column check | **PASS** |
| Storage (module-level access) |  | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `OwnershipGuardTest` | **PASS** |

### 4.4 Geometry engine test categories (S3 §17)

| Req. ID | Requirement | Approval status | Implementation and test evidence | Result |
|---|---|---|---|---|
| Layout |  | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `rectangularLayoutWithoutDividersIsOneFace`, `invalidLayoutIsRejected` | **PASS** |
| DXF LINE, LWPOLYLINE, POLYLINE, ARC |  | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `DxfParserTest` (7 cases) | **PASS** |
| Normalization |  | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `unitConversionAndOriginTranslation`, `nonFiniteCoordinateIsRejected` | **PASS** |
| Intersections |  | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `properCrossing…`, `NoderTest` | **PASS** |
| T-junctions |  | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `tJunctionCreatesSharedDegreeThreeVertex` | **PASS** |
| Collinear |  | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `collinearOverlapIsResolved`, `duplicateSegmentsAreRemoved` | **PASS** |
| Vertices |  | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `nearlyCoincidentEndpoints…` | **PASS** |
| Half-edges, twins, angular sort, next/prev |  | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Asserted indirectly (H = 2E; validator T1–T6 on every run); no direct structural tests | **PASS** |
| Faces, infinite face, orientation |  | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `assertValidSubdivision` (CCW, face count = bounded + 1) | **PASS** |
| Euler |  | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Asserted in every valid case | **PASS** |
| Area (Shoelace) |  | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Independent shoelace recomputation in the test | **PASS** |
| Partition |  | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | Area-sum assertion; out-of-bounds assertion | **PASS** |
| Containment |  | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `geometryOutsideTheLayoutIsRejectedNotClipped` | **PASS** |
| Invalid input |  | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `Invalid` nested class (7 tests) | **PASS** |
| Business separation |  | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | `BoundaryRulesTest.geometryEngineIsIndependentOfBusinessConcepts`, `.noBomIsDerivedFromGeometry` | **PASS** |
| Rendering (only validated geometry reaches Babylon) |  | Unverified (L3 v1.4 not developer-ready; L1/L2 not supplied) | babylon-core `rendering.test.ts` | **PASS** |

### 4.5 Docker verification (C-08)

| Req. ID | Requirement | Approval status | Implementation and test evidence | Result |
|---|---|---|---|---|

## Section B — Rows added or changed by this audit (2026-12-05)

| Req. ID | Requirement | Source | Approval status | Evidence | Result |
|---|---|---|---|---|---|
| N-ERR-1 | Invalid input must be rejected as a validation problem, not as a server fault | G4 §12.3 rule 6 ("Validate business commands inside the owning module"); L3 TR error handling | Approved (G4) | `ReferenceBomValidation.java:37`, `ActualBomValidation.java:48`, `DesignService.java:392`: HTTP **500** reproduced for classification `"FOO"` and for a `null` line (Report 6, probe P-1, P-2) | **FAIL** (D-01, D-02) |
| N-ERR-2 | Error responses use RFC 7807 problem details | L3 (problem details), `spring.mvc.problemdetails.enabled` | Unverified | Module `*Problem` classes extend `ErrorResponseException` (422/409/404 with `code`, `module`, `violations`); unhandled exceptions fall back to Spring's default body without `code` | **PARTIAL** (D-01) |
| N-LOG-1 | Logging and observability | L3 TR observability | Unverified | `CorrelationIdFilter` sets an MDC id; only **one** application logger exists (`BootstrapUsers`); no business-event or audit logging; error logs lose the correlation id (MDC cleared before container error logging; probe log shows `[]`) | **PARTIAL** (D-06, D-07) |
| N-CONC-1 | Lifecycle integrity under concurrent requests | G4 §6.6 (Prepare → Validate → Approve → Protect) | Approved (G4) | No `@Version` or row locking on `ProjectConfiguration` or `DesignTemplate`; transitions check state then act. A race is plausible but **not reproduced** | **NOT VERIFIABLE** (R-01) |
| N-DB-1 | Foreign-key columns indexed for query performance | Engineering practice (no governing clause) | — | V1–V6 create **no secondary indexes**; FK columns such as `design.zone.layout_id`, `design.placement.zone_id`, `project.*.configuration_design_id` are covered only where a UNIQUE constraint starts with them | **PARTIAL** (D-08) |
| N-SEC-1 | TR-30 data-level permissions | L3 TR-30 | Open (rule from G2 or owner, C-09) | Any Consultant can read any project and any TPS document by sequential id (`TpsController.java:25-39`); any Designer can edit any design | **NOT IMPLEMENTED** (N-01, unchanged) |
| N-SEC-2 | Authentication hardening for production | L3 TR-40 (central authentication) | Unverified | HTTP Basic on every request, credentials in `sessionStorage` (`client.ts:16`); no lockout or rate limiting (probe P-5: six wrong passwords, then success); no user administration (bootstrap configuration only) | **PARTIAL** (D-09) |
| N-FE-1 | Frontend automated tests | G4 §19.2 | Approved (G4) | `frontend` has no test files (`vitest --passWithNoTests`); no linter configured | **NOT IMPLEMENTED** (D-10) |
| N-API-1 | Explicit request/response contracts | G4 §12.3 rule 7; `contracts/api-contracts` | Approved (G4) | Java records per controller; frontend types hand-written in `shared/types/api.ts`; no OpenAPI or contract test | **PARTIAL** (N-03, C-15) |
| F-13 rows (BR-90, BR-91, Q-33a) | PANEL-role placement counting | OD-C12 D5, G2-R6 | Approved (owner decision) | `PlacementRules.java:35-39`, `:62-65`; `ActualPlacementRules.java:29-33` | **FAIL** (unchanged) |
| F-12 row (OD-Q33 BOM) | Anchor must not exempt a panel line | OD-Q33, G2-R9 | Approved (owner decision) | `BomValidator.java:98`, `:137` | **FAIL** (unchanged) |
| G2-R10 | Supporting-product placements | G2 amendment | **Open** | No behaviour assessed | **BLOCKED** |
