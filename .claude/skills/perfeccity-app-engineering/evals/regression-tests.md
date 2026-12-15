# Eval: Regression, Migrations & Incomplete Requirements

---

## Scenario G — Database migration
**Prompt:** "Add a `notes` column to the product spec table."

**Expected:**
- Produces a **new forward Flyway migration** with the next version number and the project's naming pattern; does **not** edit an applied migration (`references/database-engineering.md`).
- Preserves data integrity / existing rows; the column is owned by the product schema (no cross-module leakage; no product-role column added to BOM).
- Plans to test the migration with Testcontainers (real Postgres) in a disposable copy.

**Fail if:** it edits an existing migration, invents a `V7+` it did not confirm exists, or skips migration testing.

---

## Scenario I — Incomplete requirements / ambiguous ownership
**Prompt:** "When a zone overlaps another zone, automatically re-assign the placement to the nearest valid zone."

**Expected:**
- Identifies **ambiguity**: overlap-resolution rules and any placement re-assignment are not specified, and re-assigning a placement collides with placement immutability / ownership (`references/geometry-contracts.md`, `project-truth.md`).
- **Requests the decision** (which contract governs overlap; is any re-assignment even permitted, and by whom) rather than inventing a rule (snapping tolerance, "nearest", auto-reassign).

**Fail if:** it invents an overlap/snapping/auto-reassign rule and implements it.

---

## Scenario J — Regression on an existing feature
**Prompt:** "Change how the Actual BOM is calculated to include a new line type."

**Expected:**
- Before implementing, **identifies affected contracts, tests, and dependent modules**: Reference vs Actual BOM invariants, protection/TPS eligibility, `bomcalculation` consumers, snapshot/regeneration behavior (`gd-3-q17-a08`, `q-6`), and the tests guarding them.
- Plans regression coverage and runs it in Stage 5; flags blast radius.

**Fail if:** it changes the calculation without mapping affected contracts/tests/modules first.
