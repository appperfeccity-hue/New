# Product Truth

**Owner:** Admin / Product authority. **Module:** `product` (`product/api`, `product/internal`).

Product Truth is the authoritative source for product identity and physical product attributes. Everything else *consumes* it.

## Responsibilities (owned here, nowhere else)

Product Master; SKU identity; product specifications; physical dimensions and geometry; cross-sections and profiles; material, finish, colour; coverage capability; technical specifications; **canonical product roles**; **BOM classification**.

## Canonical Product Role & classification — the independence rule

Authoritative contract: `docs/contracts/g2-amendment-primary-product-role-v1.0-rev10.md` (confirm rev10 is still live before citing); related: `docs/decisions/stage-1-product-truth-classification-decision-record.md`, `docs/decisions/stage-2-product-role-decision-record.md`, `docs/decisions/adr-ab-01-product-role-lock.md`.

Rules you must enforce:

- The Product Role (e.g. `PANEL` / `SUPPORTING_PRODUCT`) and BOM classification are defined by rev10 as **explicit, persisted Product Truth attributes**. **At the current commit (`ba49f66`) they are contract-approved but NOT implemented and NOT AUTHORIZED** (rev10 "Implementation status: NOT AUTHORIZED", line 14; the AB-01 role lock is "not yet implemented", stage-3c Q-S3-13a). The rules below govern *if/when* implementation is separately authorized.
- They are **never derived or inferred** from family, category, profile, variant, name, installation-product flag, visibility, or naming. (Stage 1: the independent product-classification attributes.)
- **Consistency checks may reject an invalid combination; they must never fill in or change another attribute.** A cross-attribute *constraint* (e.g. "this role requires that classification") is permitted and is **not** inference — it rejects, it does not backfill. Do not confuse "attributes are independent" with "attributes may not constrain each other."
- Do not place a role column in BOM tables. Role lives in the Product schema. Consumers read it read-only.
- Respect the product-role **lock** behavior defined in `adr-ab-01-product-role-lock.md` and the governing contract (role immutability conditions, e.g. at/after publication). Read the live contract for exact trigger and scope before changing anything.

> When asked to implement or change role/classification logic, read the live contract first. If the contract is at a revision whose implementation is **not yet authorized**, specify and escalate; do not implement on your own authority.

## Hard "do not" list

- Do not create a second product master anywhere (especially not inside Design — Eval Scenario C).
- Do not duplicate product attributes into Design or Project as a cache "for convenience"; consume via the module's public API.
- Do not infer canonical attributes from heuristics (SKU prefix, category name, naming conventions). (Invariant 7.)
- Do not introduce SKU versioning or design versioning as a workaround for an ownership problem.

## When you touch this module

1. Confirm the change is genuinely a Product Truth change and not a consumer concern leaking upward.
2. Keep repositories and entities in `product/internal`; expose only what consumers need through `product/api`.
3. Any schema change → Flyway migration (`database-engineering.md`), with DB-level enforcement of applicability/constraints where the contract requires it.
4. Tests must assert the invariants (role not inferable; constraint rejects but does not backfill; lock respected), not merely that code runs. (`test-engineering.md`.)
