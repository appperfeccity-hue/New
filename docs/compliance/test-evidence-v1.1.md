# Test evidence v1.1

**Run date:** 2026-12-04, on the corrective-work commit of branch `ccr-37d4b53a-m4czd4`
**Commands:** `mvn -o test` (in `backend/`) · `npm test` and `npm run build` (repository root)

Passing tests show only that the code behaves as the tests describe. They are evidence for the rows cited in
`compliance-audit-v1.1.md`, not proof of compliance with G1, G2 or G3, which have not been supplied.

## Summary

| Suite | Tests | Failures | Skipped |
|---|---|---|---|
| Backend (JUnit 5, Testcontainers PostgreSQL 16) | 146 | 0 | 0 |
| `@wallcraft/babylon-core` (Vitest) | 15 | 0 | 0 |
| Frontend | no test files; `tsc` type check and `vite build` succeed | — | — |
| Docker | image built; container started healthy with PostgreSQL; MinIO not run (see audit §4.5) | — | — |

## Backend tests by class

| Class | Tests | Covers |
|---|---|---|
| `architecture.ArchitectureTest` | 4 | `ApplicationModules.verify()`, exactly seven modules, no dependency on `project`, documentation (AC-01, §19.3 #1–3, #12) |
| `architecture.BoundaryRulesTest` **(new)** | 8 | API boundary: no entities, repositories or internal types in `api` (TR-50 to TR-53); entities and repositories module-internal; BOM Calculation has no persistence; TPS has no access to Project; geometry engine independent of business concepts; no BOM depends on geometry (AC-26) |
| `architecture.PersistenceOwnershipTest` **(new)** | 2 | Every migration touches only its owner's schema; BOM Calculation and Infrastructure own no schema (DR-02, DR-37) |
| `bomcalculation…BomValidatorTest` | 21 | BR-90, BR-91 (distinct `skuId`, OD-Q33), reuse (BR-92), anchors (BR-96), combinations (BR-100/101), classification permission (BR-98), Installation Products (BR-97); **new:** reuse counts once, BOM is not the authority for Zone completeness; **OD-Q33 BOM extension cases 1–8** (one PRIMARY line per Zone, quantity > 1 allowed, OPTION anchoring, ADD-ON independence) |
| `bomcalculation…VarianceCalculatorTest` **(new)** | 1 | All variance statuses; inputs unchanged (AC-07) |
| `design…GeometryEngineTest` | 24 | DCEL normal, degenerate, invalid and determinism cases (S3 §17) |
| `design…NoderTest`, `ArcApproximationTest` | 5 | Intersections, arcs |
| `design…dxf.DxfParserTest` **(new)** | 7 | LINE, LWPOLYLINE (bulge, closed), **POLYLINE with VERTEX/SEQEND**, ARC, unsupported entities, `$INSUNITS`, malformed numbers (GR-31) |
| `design…placement.PlacementRulesTest` **(new)** | 16 | OD-Q33 levels A and B, including the clarification regression cases 1–7 and separate reporting of the two limits |
| `design…zone.ZoneAssociationTest` **(new)** | 3 | 5 faces accepted, **6 faces rejected (AC-30)**, one-to-one Zones (AC-29) |
| `infrastructure…storage.OwnershipGuardTest` **(new)** | 3 | Module-level storage access (DR-45, DR-46), key validation |
| `product…parameters.ParameterRegistryTest` **(new)** | 6 | Invalid definitions rejected at load (CPD-07/08, AC-22); derived input rejected (CPD-05, AC-21); other-owner parameter rejected (CPD-04); placeholder defines no invented derived parameter (C-04) |
| `project…placement.ActualPlacementRulesTest` **(new)** | 9 | OD-Q33 level C including case 8 (duplicate Primary placements, same `skuId`); Zone containment (C-02) |
| `tps…document.TpsDocumentAssemblerTest` **(new)** | 5 | Exact official title; no commercial content; request contract has no commercial field (BR-63, AC-06); unscaled geometry, no derived area (C-03) |
| `integration.WallcraftFlowIntegrationTest` | 32 | **25-case role matrix (new)**; Product identity rules; **AC-19 activation, AC-20 retired id (new)**; **DB identity and delete triggers (new)**; **C-01 schema check (new)**; **C-05 SKUs (new)**; end-to-end flow including **OD-Q33 publication block, reuse, and rejection of a second same-`skuId` Primary placement; no project endpoint creates a placement; duplicate PRIMARY BOM lines rejected on Reference and Actual BOM save**, **C-02 out-of-Zone rejection**, **AC-04 in PREPARED, VALIDATED and APPROVED**, **C-03 PDF text check**, TPS association in Project |

## babylon-core tests

| File | Tests | Covers |
|---|---|---|
| `test/polygon.test.ts` | 9 | Polygon utilities |
| `test/rendering.test.ts` **(new)** | 6 | Zone vertices rendered at validated coordinates without scaling (AC-15, C-03); no network/API access, browser persistence or business concepts in `src/` (§19.3 #11) |
