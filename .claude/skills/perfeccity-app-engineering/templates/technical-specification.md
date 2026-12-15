# Technical Specification — <feature/change name>

> Stage 2 artifact. No code until this is written and Stage 3 approval is obtained for any material architectural/governance change.

- **Spec ID / date:**
- **Author:**
- **Status:** Proposed | Approved | Rejected | Open
- **Branch / base commit:**

## 1. Objective
What outcome is required, in one or two sentences.

## 2. Scope
In scope / out of scope. Explicitly list what this change does **not** do.

## 3. Business authority & module ownership
- Authoritative owner of each fact touched: Product | Design | Project Truth.
- Owning module(s) and whether only their `api`/`internal` are involved.
- Confirm no second authority is created and no owner attribute is duplicated into a consumer.

## 4. Governing contracts / decisions
Exact paths + revisions of the contracts and decision records that govern this change (e.g. `docs/contracts/…`, `docs/decisions/…`). Cite only what you have read.

## 5. Input contract
Inputs, their source modules/APIs, and validation expectations.

## 6. Control rules / invariants in play
Which of the seven hard invariants apply, and how this change upholds each (placement immutability, two-BOM, TPS-not-quotation, role independence, boundaries, no heuristics).

## 7. Output contract
Outputs, consumers, and any public `api` surface changes.

## 8. Data changes
Schema/migration changes (new forward Flyway migration), constraints (reject-not-backfill), identifiers preserved.

## 9. API changes
New/changed endpoints, request/response shapes, authz requirements.

## 10. UI changes
Components, affordances added/withheld (confirm no forbidden placement affordance), lifecycle gating.

## 11. Security implications
Authn/authz impact (allow + deny), exposure, secrets, personal-data handling.

## 12. Acceptance criteria
Testable statements, each mapped to a test in Stage 5. Include negative cases for every invariant.

## 13. Conflicts / missing decisions / open questions
Anything ambiguous or unresolved. If a required rule is missing, this spec must request the decision — not invent it.

## 14. Architecture-change flag
Does this require a change to approved architecture (new tech/dependency, microservice split, auth-scheme change, new BOM type, role inference)? If yes → **requires explicit human governance approval** before Stage 4.
