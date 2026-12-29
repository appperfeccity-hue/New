# WallCraft OS

Wall-design and production-specification app for Perfeccity: one Spring Modulith application with a React front end.
Flow: Product → Design → Project → Actual BOM → TPS.

## Core principle

> **Dependencies must follow business ownership, not convenience.**

Before you add an import, API call, event, foreign key or copied field:

1. Name the fact you need and the module that owns it. If the owner is unclear, stop and ask.
2. Let the consumer call the owner's `api`. An owner never depends on its consumers.
3. If the dependency is not already allowed, do not add it. It is an architecture change that needs approval.
4. If it seems to be needed the other way round, the work is probably in the wrong module.

| Owner | Module | Decides |
|---|---|---|
| Admin | `product` | What a product is |
| Designer | `design` | How products are arranged; the Reference BOM |
| Consultant | `project` | What one customer's wall gets; the Actual BOM |
| No one | `bomcalculation`, `tps` | Nothing. They check or print what the owner sends |
| No one | `security`, `infrastructure` | Nothing about the business |

Nothing depends on `project`, not even through an event listener.

These instructions are mandatory. They cannot technically block an action, so stop and ask when one of them would be
broken. A passing test, hook, check or evaluation is not approval. Only Akshay can approve a change to a business rule,
contract, architecture decision or authority, and the approval must be recorded.

## Never break these

- The Consultant never creates, moves, deletes or swaps what the Designer placed.
- A published design and a protected BOM never change.
- People type BOM quantities, wastage included. Never calculate them.
- Never infer a product fact from a name or code, and never invent a SKU, size or rule.
- Check and report problems. Never correct them silently.
- The TPS carries no prices.

## Ask Akshay first

- Before you commit, push, merge or deploy. Approval of one step does not cover the next.
- Before you add a module, dependency, entity, identifier, role or technology.
- When a rule is missing or two sources disagree. Silence, existing code and AI reviews are not approval.

Work on a separate branch. For an audit or research task, change no files.

## Where the detail is

Use the `perfeccity-app-engineering` skill for any change. It loads the right reference for the task.

| Need | Read |
|---|---|
| Allowed dependencies, worked examples | skill: `references/module-boundaries.md` |
| Product, Design or Project rules | skill: `references/product-truth.md`, `design-truth.md`, `project-truth.md` |
| BOM, quotation list and TPS | skill: `references/bom-and-tps.md` |
| Geometry, database, backend, front end, tests | skill: the matching file in `references/` |
| Which documents are authoritative | skill: `references/architecture-contract.md` |
| API endpoints | `docs/api/README.md` |
| Tables and migrations | `docs/data-model/README.md` |
| Architecture | `docs/architecture/README.md` |
| Decisions | `docs/decisions/` |
| What each build step does | `docs/implementation/` |
| Setup and running locally | `README.md` |

## Before you say it is done

- Java, SQL or module boundaries: `mvn -f backend/pom.xml verify` (needs Docker)
- TypeScript: `npm test` and `npm run build`

Report the real result. If something could not run, say so. If an architecture test fails, fix the code, not the test.

Keep this file short: principles here, detail in the skill or `docs/`.
