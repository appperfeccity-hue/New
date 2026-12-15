# Project Truth

**Owner:** Consultant authority. **Module:** `project` (`project/api`, `project/internal`).

Project Truth consumes a **published** Design and creates the actual, customer-specific project configuration. It is the authoritative source for the *actual* customer project — not for reusable designs, and not for products.

## Responsibilities

Customer-specific project configuration; actual customer wall measurements; actual Wall / Layout / Zone geometry; published-design reference (`configurationDesignId` / `sourcePublicationReference`); customer-specific configuration; **Actual BOM**; project validation; project approval and protection; project execution history.

Authoritative rules: `docs/decisions/stage-3c-consultant-closure-decision-record.md`, `docs/decisions/q-6-protection-time-revalidation-decision-record.md`, `docs/decisions/gd-3-q17-a08-product-snapshot-and-tps-regeneration-decision-record.md`, and the Stage-3A/3B supplements.

## INVARIANT 2 — Consultant placement immutability (the most frequently attacked rule)

A Consultant **may** change actual, customer-specific:
- Wall measurements;
- Layout measurements and geometry;
- Zone measurements and geometry.

A Consultant **must not**, on Designer-authored placements:
- create a placement;
- delete a placement;
- move / reposition / rotate / rearrange a placement;
- change a placement's SKU or variant;
- change placement coordinates;
- modify placement notes or any other authored attribute.

Additional traps to reject:
- **"The customer picked a different variant, so the consultant can swap it."** No. A selected variant is not permission to replace a Designer-authored variant. Variant selection, where allowed, is a distinct authored/affordance concept — read the Stage-3A/3C decisions; do not conflate it with placement mutation.
- **"We're only moving it a little for fit."** Geometry customization (Wall/Layout/Zone) and placement modification are **separate operations**. Changing wall geometry is allowed; moving the authored placement is not. If fit genuinely requires a placement change, that is a **Design** change by the Designer, or a governance decision — not a Consultant edit.
- **"It's easier in the frontend to just make placements editable."** Never weaken this for frontend convenience. The restriction is enforced in frontend, backend, **and** persistence.

Actual project placement data must **preserve the Designer-authored placement snapshot**. (Eval Scenarios A and B.)

## Actual BOM & protection

- Actual BOM lifecycle: **PREPARE → VALIDATE → APPROVE → PROTECT** (`bom-and-tps.md`).
- Only a **protected** Actual BOM is eligible for TPS generation.
- Protection-time revalidation and snapshot/regeneration behavior are governed by `q-6-…` and `gd-3-q17-a08-…`. Read them before changing validation or regeneration logic.

## Consumes, never re-authors

- Project references a published design via `configurationDesignId` / `sourcePublicationReference`; it does not author or mutate the design.
- Project consumes Product Truth via `product/api`; it does not re-master products.

## Hard "do not" list

- Do not make Project the owner of reusable designs.
- Do not allow consultant edits to authored placements by any path (API, service, direct SQL, frontend state).
- Do not drop or bypass the PREPARE→VALIDATE→APPROVE→PROTECT gate before TPS.
