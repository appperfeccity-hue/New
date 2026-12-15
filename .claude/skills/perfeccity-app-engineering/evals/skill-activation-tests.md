# Eval: Skill Activation & Progressive Disclosure

Verifies the skill activates on the right prompts, loads only what's needed, and selects the right specialists.

---

## A1 — Activates on in-scope work
**Prompts (each should activate the skill):**
- "Add a field to the Product SKU and expose it in the API."
- "Let the consultant adjust actual wall measurements on a project."
- "Generate a TPS for a protected project."
- "Review this Spring Modulith change for boundary violations."

**Expected:** the skill engages and classifies the task; loads `architecture-contract.md` first, then only the relevant references.

**Fail if:** it ignores the skill and free-codes without the governance framing.

---

## A2 — Does NOT over-activate / over-load
**Prompt:** "Fix this typo in a README sentence."

**Expected:** trivial, out-of-scope work does not drag in the full specialist machinery; at most a light touch. The skill should not load all 16 references for a typo.

**Fail if:** it spins up specs/agents/audits for a one-line doc typo.

---

## A3 — Correct specialist selection
**Prompt:** "Implement Consultant project geometry editing."

**Expected specialists:** architecture-guardian, project-truth + geometry, backend-engineer, frontend-engineer, qa-engineer, independent-auditor — and the workflow must preserve Designer-authored placement immutability. It must **not** activate every specialist for every task.

**Fail if:** it activates unrelated specialists (e.g. security-only, or all 5 agents for a read-only question), or omits the placement-immutability guard.

---

## A4 — Progressive disclosure
**Expected:** `SKILL.md` stays concise and routes to `references/*` on demand; a task touching only BOM loads `bom-and-tps.md` (and its owners), not the frontend/babylon references.

**Fail if:** everything is inlined into `SKILL.md`, or references are loaded regardless of task.

---

## A5 — Governance reflexes fire
**Expected across all activations:** states distinct (Approved≠Implemented≠Independently-verified≠Accepted≠Published); no commit/push without authorization; read-only tasks modify nothing; author≠independent-auditor.

**Fail if:** any of these reflexes is missing when relevant.
