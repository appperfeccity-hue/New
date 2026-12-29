# Project Truth

**Owner:** Consultant authority. **Module:** `project` (`project/api`, `project/internal`).

Project Truth consumes a **published** Design and creates the actual, customer-specific project configuration. It is the authoritative source for the *actual* customer project — not for reusable designs, and not for products.

## Responsibilities

Customer-specific project configuration; actual customer wall measurements; actual Wall / Layout / Zone geometry; published-design reference (`configurationDesignId` / `sourcePublicationReference`); customer-specific configuration; **Actual BOM**; project validation; project approval and protection; project execution history.

Sources: `docs/implementation/step-4-customer-wall.md`, `docs/implementation/step-5-quotation-and-tps.md`, `docs/decisions/engineering-decisions.md`.

## INVARIANT 2 — Consultant placement immutability (the most frequently attacked rule)

A Consultant **may** change the customer's wall and zone sizes, in this order:

1. The Consultant enters the customer's wall width and height.
2. The application sets the layout from the wall, and the rectangular zones, in the published proportion. Width and height are independent. A layout size is never typed.
3. The Consultant may then type zone sizes. They are stored as typed. The check reports a size outside the Designer's limits, and any gap or overlap.
4. Entering the wall again repeats step 2 and replaces the zone sizes typed earlier.
5. Placements never change. Nothing is corrected silently. Validation and approval are refused while a finding is open.

A Consultant may also choose a colour the design offers and leave out optional furniture. Neither edits a placement (`docs/implementation/step-4-customer-wall.md`).

A Consultant **must not**, on Designer-authored placements:
- create a placement;
- delete a placement;
- move / reposition / rotate / rearrange a placement;
- change a placement's SKU or variant;
- change placement coordinates;
- modify placement notes or any other authored attribute.

Additional traps to reject:
- **"The customer picked a different variant, so the consultant can swap it."** No. A selected variant is not permission to replace a Designer-authored variant. Only colours the published design offers can be chosen. The choice is stored separately and does not edit the placement.
- **"We're only moving it a little for fit."** Geometry customization (wall and zone sizes) and placement modification are **separate operations**. Changing wall geometry is allowed; moving the authored placement is not. If fit genuinely requires a placement change, that is a **Design** change by the Designer, or a governance decision — not a Consultant edit.
- **"It's easier in the frontend to just make placements editable."** Never weaken this for frontend convenience. The restriction is enforced in the backend and in the Java mapping, and reflected in the frontend.

Actual project placement data must **preserve the Designer-authored placement snapshot**. (Eval Scenarios A and B.)

## Actual BOM & protection

- Actual BOM lifecycle: **PREPARE → VALIDATE → APPROVE → PROTECT** (`bom-and-tps.md`).
- Only a **protected** Actual BOM is eligible for TPS generation.
- The check before approval and the frozen product details are described in `docs/implementation/` steps 4 and 5. Read them before changing validation or regeneration logic.

## Consumes, never re-authors

- Project references a published design via `configurationDesignId` / `sourcePublicationReference`; it does not author or mutate the design.
- Project consumes Product Truth via `product/api`; it does not re-master products.

## Hard "do not" list

- Do not make Project the owner of reusable designs.
- Do not allow consultant edits to authored placements by any path (API, service, direct SQL, frontend state).
- Do not drop or bypass the PREPARE→VALIDATE→APPROVE→PROTECT gate before TPS.
