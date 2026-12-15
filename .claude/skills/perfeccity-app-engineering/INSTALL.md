# Installing `perfeccity-app-engineering`

This is a **project-level Claude Code skill**. It is authored to live at:

```
/home/user/New/.claude/skills/perfeccity-app-engineering/
```

alongside the repo's existing `babylonjs-engine` skill. That placement makes it active for any Claude Code session working in this repository.

## Layout

```
perfeccity-app-engineering/
├── SKILL.md                      # master orchestrator (frontmatter + lifecycle + invariants)
├── references/                   # 16 progressive-disclosure references
│   ├── architecture-contract.md  │   ├── backend-engineering.md
│   ├── product-truth.md          │   ├── frontend-engineering.md
│   ├── design-truth.md           │   ├── database-engineering.md
│   ├── project-truth.md          │   ├── babylon-engineering.md
│   ├── module-boundaries.md      │   ├── security-engineering.md
│   ├── geometry-contracts.md     │   ├── test-engineering.md
│   ├── bom-and-tps.md            │   ├── independent-audit.md
│   │                             │   ├── git-governance.md
│   │                             │   └── evidence-management.md
├── agents/                       # 5 specialist sub-agents
│   ├── architecture-guardian.md  ├── backend-engineer.md
│   ├── frontend-engineer.md      ├── qa-engineer.md
│   └── independent-auditor.md
├── templates/                    # 4 workflow templates
│   ├── technical-specification.md ├── implementation-report.md
│   ├── test-evidence-report.md    └── audit-report.md
├── evals/                        # 6 behavioral acceptance suites (scenarios A–J + activation)
├── INSTALL.md                    # this file
└── VALIDATION.md                 # validation results, activation demo, limitations, final report
```

## Verify installation

1. **Files present** — the tree above exists under `.claude/skills/perfeccity-app-engineering/`.
2. **Skill is discovered** — start a Claude Code session in the repo and ask something in scope (e.g. *"Add a field to the Product SKU and expose it in the API"*). The skill should engage and apply the governance framing. List available skills to confirm `perfeccity-app-engineering` appears.
3. **Frontmatter valid** — `SKILL.md` and each `agents/*.md` begin with a well-formed YAML frontmatter block (`name`, `description`; agents also `tools`, `model`).

## Notes on scope & activation

- **Agents:** Claude Code registers subagents from `.claude/agents/` (project/user) or a plugin's `agents/`; this repo's `.claude/` currently has no `agents/` directory, and a `skills/<name>/agents/` path is not a documented auto-registration location. Treat these `agents/*.md` as **role briefs** the skill loads and runs inline. To make them invokable subagents, copy them to `.claude/agents/` or package the skill as a plugin (a layout change needing separate authorization). The external reviewer should confirm the behavior on the installed version. See VALIDATION.md "Known limitations".
- **Progressive disclosure:** `SKILL.md`'s `description` is the activation hook; the body routes to `references/*` on demand so context stays small.

## Alternative placements

- **User-level** (`~/.claude/skills/perfeccity-app-engineering/`): active across all your sessions on this machine, independent of this repo's version control. Copy the same tree there.
- **Scratchpad staging** (as built): `…/scratchpad/perfeccity-app-engineering-skill-2026-12-15/stage/perfeccity-app-engineering/`. Durable only until the scratchpad is cleared — copy it into one of the above to keep it.

## Governance

Installing this skill adds new files to the repository working tree. It makes **no commit and no push** — committing/publishing is a separate, explicitly-authorized step (see `references/git-governance.md`). The skill does not modify any existing repository source.
