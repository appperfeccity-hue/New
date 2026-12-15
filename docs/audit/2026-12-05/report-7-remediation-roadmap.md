# Report 7 — Prioritized Remediation Roadmap

| | |
|---|---|
| **Audit date** | 2026-12-05 |
| **Status** | **Proposal.** Nothing here is authorized. No code has been changed. |

Principle: the smallest correction that satisfies the approved rule; no change to approved architecture; no open
decision closed by assumption.

## P0 — Critical architectural or data-integrity defects

| # | Correction | Defects | Depends on | Owner decision needed |
|---|---|---|---|---|
| P0-1 | Product Role in Product Truth; role-based BOM counting and supporting-product anchors (assessment v1.1 steps S-1, S-4a) | D-03 (F-12), D-05 (F-06) | G2 reconciliation; ARCH-P2, ARCH-P3 approval; implementation authorization | Q-ROLE-1 (for S-4b only); Q-ROLE-2 (S-4c) |
| P0-2 | PANEL-only placement counting and completeness in Design and Project (S-5, S-6) | D-04 (F-13) | As P0-1 | **G2-R10** for any change to whether supporting placements are accepted |
| P0-3 | Product Role lock at publication (ADR AB-01, S-2) | Enforcement of approved G2-R5 / G2-R5b | ADR AB-01 approval; ADR-Q1–Q3 | ADR-Q1–Q3 |
| P0-4 | Concurrency test for the Actual BOM lifecycle; add optimistic locking if R-01 is confirmed | R-01 | None for the test | None |

P0 items are classed critical because they concern frozen OD-Q33 enforcement and protected-BOM integrity, which flow
into the TPS.

## P1 — Mandatory compliance corrections

| # | Correction | Defects | Depends on | Owner decision needed |
|---|---|---|---|---|
| P1-1 | Validate enum and null input in BOM builders; return 422 problems | D-01, D-02 | None (no business rule) | None |
| P1-2 | Wire CPD control parameters to workflow gating | D-11 (F-05) | G3 frozen CPD | — |
| P1-3 | Three isolated 3D environments; Product 3D | D-12 (F-07), N-02 | Scope decision C-10 | C-10 |
| P1-4 | Data-level permissions (record ownership / team scoping), including TPS documents | N-01, R-03 | Rule from G2 or owner (C-09) | C-09 |
| P1-5 | API contracts (OpenAPI) and contract tests; align frontend types | N-03, N-API-1 | G2 signatures (Q-26) | — |
| P1-6 | Production authentication mechanism; remove DB password fallback outside dev | D-09 | Architecture decision | Authentication mechanism |
| P1-7 | Frontend tests for SKU editor, BOM editor, canvases; linter | D-10 | None | None |
| P1-8 | Replace the test that asserts F-12 (`BomValidatorTest.java:130`) as part of P0-1 | Test quality | P0-1 | — |
| P1-9 | Approve or replace developer assumptions A-01 to A-27 (e.g. A-06 unpublish, A-11 variant replacement) | REQUIRES APPROVAL rows | Owner | Yes |

## P2 — Important code-quality and maintainability improvements

| # | Correction | Defects |
|---|---|---|
| P2-1 | Additive migration with indexes on FK / filter columns | D-08 |
| P2-2 | Operational logging of lifecycle transitions; correlation id in error logs (audit trail itself waits for Q-07) | D-06, D-07 |
| P2-3 | Database trigger protecting `project.actual_bom_line` once protected (defence in depth, same pattern as product) | DB-2 |
| P2-4 | Negative-input tests across all write endpoints | Test gaps |
| P2-5 | Confirm `internal/web` controller packages | Structure S-2 |

## P3 — Optimization and cleanup

| # | Correction | Defects |
|---|---|---|
| P3-1 | Remove `frontend/tsconfig.tsbuildinfo` from git | D-13 |
| P3-2 | Remove unused API members and the unused validation starter, if G2 does not require them | D-14 |
| P3-3 | Fix BOM violation wording to "at most one" | D-15 |
| P3-4 | Orphan-object cleanup for failed TPS commits | R-02 |
| P3-5 | Review 3D bundle size | D-16 |

## Dependency summary

```
Owner / G2 inputs ──► G2 reconciliation ──► ARCH-P2/P3 approval ──► P0-1, P0-2 (excluding G2-R10 parts)
ADR AB-01 approval ───────────────────────────────────────────────► P0-3
G3 ─► P1-2      C-10 ─► P1-3      C-09 ─► P1-4      Q-26 ─► P1-5      Auth decision ─► P1-6
No dependency: P0-4 (test), P1-1, P1-7, P2-x, P3-x  (still require implementation authorization)
```
