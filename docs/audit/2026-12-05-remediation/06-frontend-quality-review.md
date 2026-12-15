# 06 — Frontend Quality Review

| | |
|---|---|
| **Date** | 2026-12-05 |
| **Status** | **No frontend file changed.** Tests and lint are proposed, not implemented (no authorization) |

## 1. Executed baseline

| Command | Result |
|---|---|
| `npm run build` | Exit 0. babylon-core `tsc` passes. frontend `tsc -b && vite build` passes. Warning: `Wall3D` chunk **1,114.97 kB** (272.37 kB gzip) |
| `npm test` | babylon-core: **2 files, 15 tests passed**. frontend: **"No test files found"**: `vitest run --passWithNoTests` exits 0 without testing anything |
| Lint | **Not executed: no linter is configured.** `frontend/package.json` scripts are `dev`, `build`, `preview`, `test`; there is no ESLint config |

## 2. Findings

| Finding ID | Original audit reference | Root cause | Correction (proposed) | Status |
|---|---|---|---|---|
| D-10 | Report 4 D-10; Report 6 §1; Report 7 P1-7 | The frontend package was set up without a test or lint toolchain. `--passWithNoTests` hides the absence of tests in a green `npm test` | Add Vitest + Testing Library (jsdom) tests for `shared/components/BomEditor.tsx`, the SKU editor, `shared/api/client.ts` (problem → `ApiError` mapping) and canvas state handling. Add ESLint (flat config, `typescript-eslint`, `react-hooks`). Remove `--passWithNoTests` once tests exist, so that a missing suite fails | **PLAN ONLY** |
| D-13 | Report 4 D-13 | `frontend/tsconfig.tsbuildinfo` is committed | Remove from git and add to `.gitignore` | **PLAN ONLY** |
| D-16 | Report 4 D-16 | Babylon bundle not split further | Review imports and manual chunks | **PLAN ONLY** |
| N-03 / C-15 | Report 5 §4 rule 7 | Frontend types are hand-written (`shared/types/api.ts`) | Generate from OpenAPI once G2 signatures exist (Q-26) | **BLOCKED** (G2) |
| F-07 / D-12 | Report 4 | 3D environments not isolated | Scope decision C-10 | **BLOCKED** |

## 3. Impact of the D-01/D-02 fix on the frontend (checked by inspection)

- `BomEditor` builds classifications only from a `<select>` of enum values or `null`, so the frontend never sends the
  malformed input that the fix now rejects.
- `shared/api/client.ts` turns any non-2xx problem body into an `ApiError` with `code` and `violations`. `BomEditor.run`
  catches it and shows it as an error. A 422 from validate or preview is therefore displayed, not swallowed.
- **Not verified by an automated frontend test**, because none exists (D-10). This is listed in report 07 as
  not executed.

## 4. Remaining risks

- No component behaviour is tested. Regressions in the BOM editor, SKU editor, canvases or error display would go
  undetected.
- No static analysis beyond `tsc`.
