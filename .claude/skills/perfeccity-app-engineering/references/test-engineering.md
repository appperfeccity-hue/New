# Test Engineering

Specification-driven and test-driven. Companion skills: `test-master`, `ecc:springboot-tdd`, `ecc:react-testing`, `playwright-expert`, `ecc:tdd-workflow`.

## The test-first loop (every material feature)

1. Define expected behavior and acceptance criteria (from the spec, Stage 2).
2. Write or update tests **first**.
3. Confirm the tests actually **detect incorrect behavior** (a test that passes against a deliberately broken implementation is not a test — use a negative control).
4. Implement the feature.
5. Run the relevant tests; record real output.
6. Run regression tests for affected contracts/modules.
7. Record evidence (`templates/test-evidence-report.md`).

## Tests must enforce business invariants, not just execution

A test that only asserts "the endpoint returns 200" is insufficient. For WallCraft, give particular attention to:

- **Consultant placement immutability** — assert that create/delete/move/rotate/rearrange/re-SKU/re-variant/re-coordinate/re-annotate on authored placements is **rejected** across API, service, and persistence; and that Wall/Layout/Zone geometry edits are **allowed**. (Negative + positive.)
- **Product role identification** — assert role/classification is read from the persisted attribute, not inferred; assert a consistency constraint **rejects** a bad combination but does **not** backfill another attribute; assert role-lock behavior.
- **Reference BOM & Actual BOM invariants** — same applicable structural invariants on both; distinct owners; no product-role column.
- **Actual BOM lifecycle** — PREPARE→VALIDATE→APPROVE→PROTECT; TPS rejected unless protected.
- **TPS** — title retains "NOT A COMMERCIAL QUOTATION" (full official title "TECHNICAL PRODUCTION SPECIFICATION — NOT A COMMERCIAL QUOTATION"); generation/regeneration/association kept as distinct concerns (code exposes `generate(...)`); no quotation behavior.
- **Project authorization** — allow and **deny** paths.
- **Geometry integrity** and **publication integrity**.
- **Module boundaries** — Spring Modulith `ApplicationModules.of(...).verify()` for cross-module changes.

## How to run (confirm real commands against the project first)

- Backend: Maven wrapper with Testcontainers, e.g. `./mvnw -q verify` or `./mvnw -q -pl <module> verify`. Use a real Postgres via Testcontainers; do not fake persistence.
- Frontend: the scripts defined in `frontend/package.json` — `dev`, `build`, `preview`, `test` (no separate `typecheck`/`lint` scripts at this commit); Playwright for E2E with pre-installed Chromium, `--trace off` unless debugging.
- Babylon: the `@wallcraft/babylon-core` test scripts; headless Chromium for render checks.
- For investigation/audit tasks, run in a **disposable copy** and modify no tracked source.

## Honesty rules

- Never claim a passing run you did not execute. If a suite fails, report it with the output and stop at Stage 5 until it is resolved or explicitly waived.
- Author-run tests are **author verification**, not independent verification (`independent-audit.md`).
