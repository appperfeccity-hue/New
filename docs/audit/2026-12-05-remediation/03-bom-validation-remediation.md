# 03 — BOM Validation Remediation (D-01, D-02)

| | |
|---|---|
| **Date** | 2026-12-05 |
| **Authorization** | "Authorize D-01/D-02 input validation fix with regression tests" |
| **Commit** | `ed86972` (local, **not pushed**) |
| **Business rules changed** | **None.** The OD-Q33 rules, the two-BOM model, BOM Calculation ownership and the lifecycle are untouched |

## 1. D-01 — Unknown classification causes HTTP 500

| Field | Content |
|---|---|
| Finding ID | D-01 |
| Original audit reference | Report 4 D-01; Report 6 probe P-1; Report 5 §4 rule 6 (FAIL); Report 7 P1-1 |
| Root cause | `ReferenceBomValidation.request` (`design`) and `ActualBomValidation.request` (`project`) convert the request text with `BomCalculationRequest.Classification.valueOf(...)`. Unknown text (`FOO`, and also lower-case `primary`) throws `IllegalArgumentException`, which no handler maps, so Spring returns its default 500 body |
| Actual correction | Each owning module checks the request **before** any conversion, through `rejectMalformed(lines)`. It is called at the start of `DesignService.previewReferenceBom` and `ProjectService.previewActualBom`, after the 404 lookup, so it also covers `saveReferenceBom` and `saveActualBom`. A non-null classification must exactly equal a name of the BOM Calculation input contract enum (`PRIMARY`, `OPTION`, `ADD_ON`; the same set as the DB CHECK constraints in V3/V4). Otherwise the module's 422 problem is returned with `code`, `module` and `violations` |
| Deliberate limits | No case normalization: `primary` is **rejected**, not mapped, because accepting it would be a contract decision. A **null** classification is still passed to the existing validation, which already decides whether it is allowed (installation products). The `valueOf` calls in the builders are kept: after the guard they can fail only through a programming error, and that should still surface |
| Files changed | `design/internal/referencebom/ReferenceBomValidation.java` (+`KNOWN_CLASSIFICATIONS`, `isKnownClassification`), `design/internal/service/DesignService.java` (+`rejectMalformed`), `project/internal/actualbom/ActualBomValidation.java` (same helpers), `project/internal/service/ProjectService.java` (+`rejectMalformed`) |
| Tests added | See §3 |
| Tests executed | See §4 |
| Verification result | **Corrected.** All endpoints return 422 (automated and live) |
| Remaining risk | The other endpoints that take a classification were checked by inspection only. Placements use the null-safe `SkuAssociationValidator.parse`, and `VariantSelectionPolicy` reads a DB-constrained value. Other malformed-input classes (oversized lists, extreme numbers) were not probed (report 07) |

## 2. D-02 — Null line element causes HTTP 500

| Field | Content |
|---|---|
| Finding ID | D-02 |
| Original audit reference | Report 4 D-02; Report 6 probe P-2 (`NullPointerException` at `DesignService.java:392`) |
| Root cause | `toInputs` (both modules) and the SKU loops dereference each list element without a null check. Jackson accepts `null` inside a `List<record>` |
| Actual correction | The same `rejectMalformed` guard reports each null element as `Entry n of the lines list is empty` and returns 422 before `toInputs` runs |
| Files changed | As D-01 (same guard) |
| Verification result | **Corrected** |
| Remaining risk | Null elements in other list-typed request fields (e.g. `entityIds` in the geometry request) were not probed |

## 3. Problem format returned

The response uses the existing module problem types, with no new error code or exception class:

```
HTTP 422
{"title":"REFERENCE_BOM_INVALID","status":422,"detail":"The Reference BOM request is malformed",
 "code":"REFERENCE_BOM_INVALID","module":"design",
 "violations":["Line 1: classification 'FOO' is not one of [PRIMARY, OPTION, ADD_ON]"]}
```

The project module returns the same shape with `ACTUAL_BOM_INVALID` and `"module":"project"`. The existing codes are
reused so that frontend handling (`violations` display) works unchanged. `detail` ("request is malformed") tells
this case apart from a business-rule rejection ("was not saved").

**Behavioural change to note:** the validate and preview endpoints used to answer only 200 with a `violations` list.
They now return 422 for **malformed** requests. Well-formed requests that break business rules still get 200 with
violations, as before.

## 4. Regression tests

| Test | Location | Cases |
|---|---|---|
| `malformedReferenceBomRequestsAreRejectedWithoutServerError` (new, `@Order(4)`) | `WallcraftFlowIntegrationTest.java:457` | Each of 4 bodies (unknown `FOO`; lower-case `primary`; `[null]`; `[valid, null]`) sent to **validate** and **save**: 8 requests, each asserting 422, `code`, `module` and non-empty `violations`. Then: the stored Reference BOM is unchanged after the rejected saves; a valid line still validates; a null classification (adhesive line) still returns 200 |
| D-01/D-02 block inside `designToProjectToTps` | `WallcraftFlowIntegrationTest.java:313` | The same 4 bodies sent to Actual BOM **preview** and **save** on a PREPARED project: 8 requests asserting 422, `ACTUAL_BOM_INVALID` and `project`. Then: state still PREPARED and Actual BOM identical to before |
| Helper `malformedLines` | `WallcraftFlowIntegrationTest.java:493` | Builds the 4 bodies |

**Proof the tests detect the defect.** With the main-code change stashed (`git stash push -- backend/src/main`),
`mvn test -Dtest=WallcraftFlowIntegrationTest` gave 33 tests and **2 errors**. Both new paths failed with
`ServletException: … IllegalArgumentException: No enum constant …Classification.FOO`. With the fix restored, the
full `mvn -B verify` passed: **147 tests, 0 failures**.

## 5. Live re-verification

The rebuilt jar was run against a fresh PostgreSQL 16 container with `evidence/live-probe.py`, phases `setup` and
`inputs`:

- the 8 Reference/Actual BOM malformed requests and lower-case `primary` returned **422** with the module problem body;
- the valid line returned 200;
- `{}` still returned 200 (O-1, unchanged by design).

## 6. Explicitly unchanged

- BOM Calculation (`bomcalculation`): no change. It still receives only valid enum values.
- No Bean Validation was introduced. The guard is plain module code, consistent with the existing validators.
- The frontend was not changed: it only ever sends enum names from fixed selectors.
