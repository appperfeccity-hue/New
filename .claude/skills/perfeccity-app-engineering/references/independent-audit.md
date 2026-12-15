# Independent Audit

Stage 6 of the lifecycle. The purpose is to catch what the author cannot see in their own work.

## The non-negotiable rule

**The implementation author must never certify their own work as independently audited.** "I implemented it and it looks correct" is *author verification*, not independent audit. These are different governance states (`SKILL.md`) and must never be collapsed.

## What counts as independent (and what does not)

- **Independent:** a reviewer who did not author or implement the change, derives conclusions from the primary sources themselves (contracts, code, test output), and does not simply restate the author's reasoning.
- **Not independent, even if it feels separate:**
  - The same agent/session that wrote the code reviewing its own code.
  - A subagent/fork spawned and steered by the author, sharing the author's context/model and controlled by the author.
  - A review that reruns the author's own asserted results and reports them as verified without independent derivation.

If genuine independence is not available in the current environment, **say so** and record the audit as *author-executed self-review pending independent verification*. Do not dress a self-review as independent. (This mirrors how this repository's governance has handled independent-review gates: when the author cannot be independent, the author recuses and the work is held for a separately appointed reviewer rather than self-certified.)

## What the auditor examines

- **Specification vs implementation** — does the code do what the spec said, and only that?
- **Authority ownership** — is every fact owned by its correct Truth module? No duplicated/second authority? (`architecture-contract.md`.)
- **Unauthorized dependencies** — any new cross-module dependency or boundary violation? (`module-boundaries.md`.)
- **Permission enforcement** — placement immutability, authz allow/deny, lifecycle gates — enforced in all layers?
- **Data integrity** — migrations safe, constraints correct (reject not backfill), identifiers preserved?
- **Security** — input validation, authz, no secrets, no sensitive exposure?
- **Test evidence** — do the tests exist, do they detect failure, were they actually run, does the output match the claim?
- **Regression risk** — affected contracts, tests, and dependent modules identified and covered?

Output: `templates/audit-report.md`, with findings ranked, each citing the primary source and a concrete failure scenario where applicable.

## Independence is not approval

Completion of independent verification does **not** itself constitute owner approval, and owner approval does **not** constitute publication to the repository default branch. Keep these states distinct (`evidence-management.md`). The `independent-auditor` agent (`agents/independent-auditor.md`) must be invoked as a separate reviewer, never by the author to rubber-stamp.
