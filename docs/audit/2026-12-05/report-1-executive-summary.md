# Report 1 — Executive Audit Summary

**Perfeccity WallCraft OS — Code Quality, Project Structure and Technical Specification Compliance Audit**

| | |
|---|---|
| **Audit date** | 2026-12-05 |
| **Code baseline** | branch `ccr-37d4b53a-m4czd4`, commit `20ba1b1` |
| **Governing references** | G4 Project Structure & Spring Modulith Architecture v1.0 (**Approved**); L3 Technical Specification v1.4 (**not yet developer-ready**, does not override L1/L2) |
| **Missing governing inputs** | L1 / G1 (functional architecture), L2 / G2 (implementation contract), G3 (frozen CPD). Every requirement whose content lives there is **BLOCKED** |
| **Auditor's position** | The code was built by the same development process that is being audited. Every conclusion below rests on code inspection, today's test execution, or a reproduced probe; none rests on documentation alone |
| **Reports** | 1 Summary · 2 Structure · 3 Traceability · 4 Defects · 5 Database & API · 6 Tests · 7 Roadmap |

## 1. Overall conclusion

- **Architecture.** The application is a genuine single-deployment Spring Modulith monolith on one PostgreSQL
  database with seven modules. The actual import graph equals the approved dependency matrix: there are no unauthorized
  or circular dependencies and no cross-module repository access, and `ApplicationModules.verify()` passes.
- **Business ownership.** Business ownership is structurally correct: three authorities, two BOMs, and a BOM
  Calculation module that owns nothing. TPS is gated on a protected Actual BOM. However, **approved business rules are
  violated in three places**: F-06, F-12 and F-13, all caused by the missing Product Role. One of them (F-12) breaks
  enforcement of the frozen OD-Q33.
- **Code quality.** Code quality is good in structure but has **confirmed robustness defects**. Malformed input
  produces HTTP 500 (reproduced). Logging is almost absent. There is no optimistic locking.
- **Development readiness.** The application is **not developer-ready in the governance sense**. L3 v1.4 itself is
  not developer-ready, G1, G2 and G3 are missing, 28 requirement rows are BLOCKED, and the developer assumptions A-01–A-27 (A-18 superseded) await
  approval.
- **Production readiness.** The application is **not production-ready**. The blockers are:
  - the OD-Q33 enforcement defects;
  - no data-level permissions (any Consultant can read any TPS);
  - HTTP Basic authentication without lockout or user management;
  - no frontend tests;
  - the MinIO/S3 path has not been verified;
  - TR-04 backups / disaster recovery are not implemented.

## 2. Scores

**Method.** Each dimension is scored 0–10 against a fixed rubric, using only evidence in Reports 2–6.

| Score | Rubric |
|---|---|
| 9–10 | Requirements met and verified; only informational findings |
| 7–8 | Met, with Low/Medium defects that do not violate an approved rule |
| 5–6 | Notable gaps, or a Medium/High defect on a required property |
| 3–4 | An approved rule violated in normal use, or a required capability largely missing |
| 0–2 | Fundamentally non-compliant |

| # | Dimension | Score | Evidence (positive / negative) |
|---|---|---|---|
| 1 | Code quality | **6** | + Layered modules, constructor injection, immutable records, pure rule classes, no entity leakage. − D-01/D-02 server errors on malformed input; a single logger; no Bean Validation; two 450–530-line services |
| 2 | Spring Modulith compliance | **9** | + Actual graph equals G4 §11.1; 14 architecture tests pass (`verify()`, ArchUnit boundary and persistence ownership); named `api` interfaces only. − `internal/web` placement awaits confirmation |
| 3 | Business ownership compliance | **6** | + Three authorities, one owner per fact, two BOMs, non-owning BOM Calculation, protected-only TPS, TPS without Project Truth. − F-06, F-12, F-13 violate approved OD-Q33 / OD-C12 rules |
| 4 | Database design | **7** | + Schema per module, no cross-schema FKs, CHECK constraints, identity and no-delete triggers, migrations verified. − No secondary indexes, no optimistic locking, protection enforced only in service, Product Role absent |
| 5 | API contract quality | **5** | + Read-only module APIs, records, problem details for handled errors. − D-01 (FAIL against G4 §12.3 rule 6); no OpenAPI/contract tests; hand-written frontend types; G2 signatures missing |
| 6 | Security | **5** | + Central deny-by-default role matrix verified by 25 cases; BCrypt; storage ownership guard; secure headers. − No data-level permissions (N-01); HTTP Basic without lockout or user management (D-09); sequential document ids (R-03) |
| 7 | Test coverage and quality | **6** | + 146 backend tests incl. Testcontainers flows, geometry categories, architecture checks; 15 Babylon tests. − No frontend tests; a test asserts the F-12 defect; no malformed-input or concurrency tests; thin product/security/project unit coverage |
| 8 | Technical specification compliance | **5** | + 249 of 292 traced rows PASS. − 9 FAIL (incl. frozen OD-Q33 enforcement), 6 NOT IMPLEMENTED, 28 BLOCKED; most PASS rows trace only to L3, which is itself not developer-ready, and cannot be confirmed against L1/L2 |

## 3. Critical and high findings

| ID | Severity | Finding |
|---|---|---|
| D-03 (F-12) | High (P0) | An anchored second panel escapes OD-Q33 BOM cardinality (`BomValidator.java:137`) |
| D-04 (F-13) | High (P0) | Placement rules count connectors/trims as Primary (`PlacementRules.java:39`, `:65`; `ActualPlacementRules.java:33`) |
| D-05 (F-06) | High (P0) | No Product Role; supporting-product anchors not enforced (`BomValidator.java:104`, `:107`) |
| D-01 | High (P1) | Malformed classification → HTTP 500 (reproduced) |
| D-11 (F-05) | High, BLOCKED | CPD control parameters do not gate workflow (needs G3) |
| R-01 | Risk (P0 test) | Lifecycle race without optimistic locking (not reproduced) |

## 4. Architectural governance rules (G4 §20 / L3 §15)

| Area | Assessment |
|---|---|
| Three authorities; no fourth | Held |
| One fact, one owner | Held structurally; the Product Role (not yet existing) will be Product-owned under the approved decisions |
| Two BOMs; BOM Calculation non-owning | Held |
| TPS non-commercial and not a Project Truth owner | Held (C-01, PDF text tests) |
| Babylon rendering-only | Held for business data; environment isolation not held (F-07) |
| Geometry ≠ BOM authority; no geometry-to-BOM quantities | Held (quantities are explicit inputs; `QUANTITY_EXPLICIT_POSITIVE`) |
| Unapproved rules not implemented | Developer assumptions A-01–A-27 (A-18 superseded) are implemented and labelled REQUIRES APPROVAL. They are disclosed, but they are implemented ahead of approval |

## 5. Final architectural acceptance test

| # | Question | Answer |
|---|---|---|
| 1 | Genuine Contract-Driven Modular Monolith? | **Yes.** One application, one database, seven Spring Modulith modules; graph verified from code and by `verify()` |
| 2 | Product, Design, Project independent authorities? | **Yes.** Separate schemas, read-only cross-module APIs, role matrix enforced |
| 3 | Each fact owned by exactly one module? | **Yes, structurally.** No duplicated ownership found; TPS association duplication was removed (C-01) |
| 4 | Dependencies controlled and verified? | **Yes** (Report 2 §3) |
| 5 | Public APIs and immutable DTOs used correctly? | **Yes**, with the validation defect D-01 at the module edge |
| 6 | Cross-module repository access prevented? | **Yes** (ArchUnit + import scan) |
| 7 | Tables and migrations consistent with ownership? | **Yes**; index and locking gaps are quality issues, not ownership issues |
| 8 | Reference and Actual BOM separated? | **Yes** |
| 9 | BOM Calculation non-owning? | **Yes**; but its validation is **wrong** for OD-Q33 (F-12) |
| 10 | TPS only from protected Actual BOM? | **Yes** (`ProjectService.java:338`; integration test AC-04 in three states) |
| 11 | Geometry, topology, placement, BOM separated? | **Yes** for geometry/topology/BOM; **placement rules defective** (F-13); supporting-product placement is an open decision (G2-R10) |
| 12 | Traceable v1.4 requirements implemented? | **Partly**: 249/292 PASS, 9 FAIL, 6 NOT IMPLEMENTED, 28 BLOCKED |
| 13 | Unresolved requirements and missing documents identified? | **Yes**: G1, G2, G3; G2-R10, Q-ROLE-1/2, MIG-01/02, A-11, ADR AB-01; A-01–A-27 |
| 14 | Security and authorization correctly enforced? | **Role-level yes; data-level no** (N-01); authentication not production-grade (D-09) |
| 15 | Tests sufficient to protect architecture and rules? | **Architecture: yes. Business rules: not fully.** One test asserts a defect; no negative-input, concurrency or frontend tests |
| 16 | Maintainable and suitable for continued development? | **Yes**, provided the P0/P1 items are addressed; the structure is clean and well-bounded |
| 17 | Before developer-ready | Supply G1/G2/G3; reconcile the G2 amendment; decide G2-R10, Q-ROLE-1/2, MIG-01/02, A-11, ADR AB-01 and A-01–A-27; L3 itself must reach developer-ready status |
| 18 | Before production | All of 17, plus P0-1 to P0-4, P1-1 to P1-7, MinIO/S3 verification, TR-04 backups/DR (N-04), and a production authentication decision |

This audit does not declare the implementation compliant or production-ready.
