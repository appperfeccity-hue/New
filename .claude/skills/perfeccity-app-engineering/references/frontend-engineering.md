# Frontend Engineering

Stack: React 19, TypeScript (`@wallcraft/frontend`), consuming the backend REST API and `@wallcraft/babylon-core` for 3D. Companion skills: `react-expert`/`ecc:react-patterns`, `typescript-pro`. Load them for mechanics.

## The governing principle: the UI never owns a business rule

The frontend is a **controlled consumer**. Every invariant in `architecture-contract.md` is also enforced server-side and in persistence; the frontend guard is an *additional* layer for UX, never the only line of defense and never a place to weaken a rule.

## Placement immutability in the UI (invariant 2)

- Do **not** expose affordances that create, delete, move, rotate, rearrange, re-SKU, re-variant, re-coordinate, or re-annotate Designer-authored placements in a Project/Consultant context.
- **Do** expose editing of actual Wall / Layout / Zone measurements and geometry (allowed Consultant operations) — as a **separate** interaction from anything placement-related.
- Do not make placements draggable "because it's easier," and do not treat a variant picker as a placement editor. A selected variant is not permission to replace an authored variant.
- If a product request says "let the consultant move the panel," treat it as a rule conflict: refuse the unauthorized behavior, cite `project-truth.md`, and offer the geometry-editing path instead (Eval Scenario A).

## API integration & state

- Types mirror the backend contract. Do not invent fields the API does not return, and do not persist a local copy of Product Truth attributes as a source of truth (consume them).
- Keep state transitions aligned with backend lifecycles (e.g. Actual BOM PREPARE→VALIDATE→APPROVE→PROTECT; disable TPS actions until protected — `bom-and-tps.md`).
- Reflect the official TPS title (which retains "NOT A COMMERCIAL QUOTATION") faithfully wherever TPS is displayed; never render TPS as a price quote.

## Workspace & conventions

- Follow existing `@wallcraft/frontend` structure, component patterns, and API-client conventions. Inspect neighboring components before adding new ones.
- Accessibility and performance per `react-expert`/accessibility skills, but never at the cost of an invariant.

## Verify (Stage 5)

- Run the scripts the project actually defines in `frontend/package.json`: `dev`, `build`, `preview`, `test` (there are no separate `typecheck`/`lint` scripts at this commit — type errors surface via `build`). Confirm the invocation (workspace vs. directory) before relying.
- Playwright E2E where the project has it; use the pre-installed Chromium and pass `--trace off` unless debugging a failure.
- Record real output; never claim a green run you did not execute.
