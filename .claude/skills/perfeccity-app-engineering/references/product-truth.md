# Product Truth

**Owner:** Admin / Product authority. **Module:** `product` (`product/api`, `product/internal`).

Product Truth is the authoritative source for product identity and physical product attributes. Everything else *consumes* it.

## Responsibilities (owned here, nowhere else)

Product Master; SKU identity; product specifications; physical dimensions and geometry; cross-sections and profiles; material, finish, colour; coverage capability; technical specifications; **canonical product roles**; **BOM classification**.

## Canonical Product Role & classification — the independence rule

Sources: `docs/implementation/step-2-product-facts.md`, `docs/decisions/adr-ab-01-product-role-lock.md`, `docs/decisions/engineering-decisions.md` (OD-C12).

Rules you must enforce:

- Admin records the Product Role (`PANEL` or `SUPPORTING_PRODUCT`) and the BOM classification as **explicit, persisted Product Truth attributes**. Implemented and merged since migration V8. A product with no role is refused as a PRIMARY placement or BOM line.
- They are **never derived or inferred** from family, category, profile, variant, name, installation-product flag, visibility, or naming.
- **Consistency checks may reject an invalid combination; they must never fill in or change another attribute.** A cross-attribute *constraint* (e.g. "this role requires that classification") is permitted and is **not** inference — it rejects, it does not backfill. Do not confuse "attributes are independent" with "attributes may not constrain each other."
- Do not place a role column in BOM tables. Role lives in the Product schema. Consumers read it read-only.
- Respect the product-role **lock**: publishing a design permanently locks the role of every product it uses as PRIMARY, even if the design is later withdrawn. The service and the database both refuse a later change.

> When asked to change role or classification logic, read the sources above first. If the change is not covered by an approval, specify it and escalate. Do not implement it on your own authority.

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
