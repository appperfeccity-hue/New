# Validation, Activation Demo, Limitations & Final Report

> **Historical record of v1.0.0. It is not validation of the present version.** Version 1.2.0 (2026-12-29) revises the engineering guidance: module dependencies, Consultant permissions, Product Role status, sources, TPS and published-design rules, commands, agent registration, and scenarios K, L and M. It changes no application behaviour. No behavioural evaluation run has been recorded for any version. Statements below about V1–V6 only, `rev10`, the Stage records, `./mvnw`, layout editing, the file inventory and the place of the agents no longer apply.

Skill: `perfeccity-app-engineering` v1.0.0. Built against repo `wallcraft-os` at branch `wp-1-placement-immutability`, commit `52a31e956d5ba226437ccf21dd5ddabbd72099d8`.

---

## 1. Validation results (actually executed)

Run from the staged package; see `logs/validation.txt` for raw output.

| Check | Result |
|---|---|
| File inventory | 34 files: 1 SKILL.md, 16 references, 5 agents, 4 templates, 6 evals, INSTALL.md, VALIDATION.md |
| YAML frontmatter parses (SKILL.md + 5 agents) | **6/6 OK** (parsed with PyYAML; SKILL has name/description/license/metadata; agents have name/description/tools/model) |
| References named in SKILL.md exist | **16/16 present**, 0 missing |
| Concrete repo paths cited in the skill exist at HEAD (anti-fabrication) | **14/14 found**, 0 not-found |
| Flyway migrations cited (V1–V6) | present at `backend/src/main/resources/db/migration/`; **V7+ absent** (correctly described as not-in-repo) |
| Forbidden-content scan (model IDs, emails, session links, personal data) | **CLEAN** |
| `SKILL.md` description length | 695 chars (concise activation hook) |

No validation step failed. These are **structural** checks (the skill is well-formed and cites only real artifacts); they do not by themselves prove model behavior — see the behavioral evals and limitations.

---

## 2. Reference-model study (Section 2 "inspect before building")

Jeff Allan `claude-skills` was cloned and inspected (not copied). Findings applied:
- **72 skills** live at `plugin/skills/<name>/SKILL.md`, packaged as a Claude Code plugin (`.claude-plugin/marketplace.json`).
- **Convention adopted:** YAML frontmatter with a concise *"Use when… Invoke to…"* `description` as the activation hook; a **Reference Guide table** that loads `references/*.md` on demand (progressive disclosure); separate `agents/*.md` with `tools` + `model: inherit`.
- **Governance reflex borrowed:** Jeff's own `architect` agent hard-codes "Never commit, stage, stash… the command reviews your diff and commits it." Mirrored into every agent here.
- **Not copied:** the 72 language/framework specialists. Only the engineering *capabilities* relevant to WallCraft were adapted, and the engineering *rules* come entirely from the repo's approved contracts/decisions, not from the reference pack.

Local convention also honored: project skills live at `.claude/skills/<name>/` (the repo already ships `babylonjs-engine` there, git-tracked).

---

## 3. Activation demonstration (walkthrough)

> A walkthrough of how the skill routes a representative request. This is a design demonstration, not an automated model run (see Limitation L4).

**Request:** *"Implement Consultant project geometry editing."* (eval A3)

1. **Activate & classify** — matches the skill's trigger set (project / geometry / consultant). Classified as a Project-Truth + geometry change with UI.
2. **Load, progressively** — `architecture-contract.md` (always first) → `project-truth.md`, `geometry-contracts.md`, `module-boundaries.md`, then `backend-engineering.md` / `frontend-engineering.md`. Does **not** load BOM/Babylon/security references it doesn't need.
3. **Specialists** — architecture-guardian (ownership/boundaries), backend-engineer + frontend-engineer (impl), qa-engineer (invariant tests), independent-auditor (Stage 6, separate from author). Not every agent for every task.
4. **Lifecycle** — Understand → Specify (`templates/technical-specification.md`) → Approve → Implement → Verify → Independent audit → Close.
5. **Invariant upheld** — Consultant may edit actual Wall/Layout/Zone geometry; **must not** move/alter Designer-authored placements. The two are separate operations; the authored placement snapshot is preserved. Enforced in UI + backend + persistence.

This is exactly the behavior the eval suites assert (`evals/permission-tests.md` A/B, `evals/skill-activation-tests.md` A3).

---

## 4. Known limitations

- **L1 — Skill-bundled agents are role briefs, not auto-registered subagents.** Claude Code registers subagents from `.claude/agents/` or a plugin's `agents/`; this repo has no `.claude/agents/`, and `skills/<name>/agents/` is not a documented auto-registration path, so the 5 agent files are loaded inline as role briefs. To make them invokable, place copies in `.claude/agents/` or package as a plugin (needs authorization). (INSTALL.md; finding A-5.)
- **L2 — References summarize; the repo is authoritative.** The references distill the approved contracts/decisions as guardrails. They can lag the live documents. The skill instructs reading the live contract before acting; a reader must still do so.
- **L3 — rev-status must be re-checked.** The skill names `rev10` of the primary-product-role contract as live *as observed at this commit*. Revision/approval status changes; verify before citing. The skill does not assert any implementation is authorized.
- **L4 — Behavioral evals are prompt-based.** The 10 scenarios (A–J) + activation suite are behavioral specifications to be run by prompting; there is no automated grader bundled unless the environment provides one (e.g. `claude plugin eval`). Structural validation was automated and passed; behavioral conformance should be spot-run after install.
- **L5 — No application code was built or tested.** Per the assignment, this task built the *skill only*; it did not modify or run the Perfeccity application. The skill's test commands (`./mvnw verify`, frontend scripts, Playwright) are prescriptions for when the skill is *used*, not runs performed here.
- **L6 — Author ≠ independent.** This VALIDATION is **author-executed** (I built the skill). It is not an independent audit of the skill. Consistent with the skill's own `independent-audit.md`, independent review by a separate party is a distinct, still-open step if desired.

---

## 5. Final implementation report

- **Delivered:** a production-shaped project skill — master `SKILL.md`, 16 references, 5 agents, 4 templates, 6 eval suites, INSTALL.md, this VALIDATION.md (34 files).
- **Engineering rules source:** the repo's approved contracts (`docs/contracts/g2-amendment-primary-product-role-v1.0-rev10.md`, Stage-1/3A/3B supplements) and decision records (Stage 1/2/3A/3B/3C, `adr-ab-01`, `gd-3-q17-a08`, `q-6`, architecture-audit owner decisions) plus the G4 Spring-Modulith architecture doc. Each cited path was verified to exist at HEAD.
- **Reference-engineering source:** Jeff Allan `claude-skills` conventions only.
- **Governance posture encoded:** seven hard invariants; seven-stage lifecycle; distinct governance states (Approved≠Implemented≠Independently-verified≠Accepted≠Published); author≠independent-auditor; no commit/push without authorization; read-only tasks modify nothing; frozen evidence preserved.
- **Repository impact:** on install, new files are added under `.claude/skills/perfeccity-app-engineering/`. **No existing source modified. No commit, no push.** Those remain separate, explicitly-authorized steps.
- **Validation:** structural checks all passed (§1); reference-model study done (§2); activation demonstrated (§3); limitations disclosed (§4).

**Governance state of this deliverable:** *Implemented (author-validated). Not independently audited. Not committed/published.*
